#!/usr/bin/env python3
"""Genera backend/src/main/resources/db/migration/V2__catalogo_datos.sql a partir de data.sql del legacy.

Solo lee legacy/BookStore (regla de oro: no escribe en él). Se ejecuta una vez; el SQL resultante se
versiona y se revisa en la PR (001, research.md R9, D07). Uso:

    python3 tools/generar-datos-catalogo.py
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
ORIGEN = RAIZ / "legacy/BookStore/WEB-INF/descr/sql/data.sql"
DESTINO = RAIZ / "backend/src/main/resources/db/migration/V2__catalogo_datos.sql"

INSERT = re.compile(r"^INSERT INTO APP\.(\w+) \(([^)]*)\) VALUES \((.*)\);\s*$")


def valores(texto: str) -> list[object]:
    """Separa la lista VALUES: cadenas SQL ('' escapa la comilla), NULL y números."""
    salida: list[object] = []
    i, n = 0, len(texto)
    while i < n:
        c = texto[i]
        if c in " ,":
            i += 1
        elif c == "'":
            i += 1
            trozos = []
            while True:
                j = texto.index("'", i)
                trozos.append(texto[i:j])
                if j + 1 < n and texto[j + 1] == "'":
                    trozos.append("'")
                    i = j + 2
                else:
                    i = j + 1
                    break
            salida.append("".join(trozos))
        else:
            j = i
            while j < n and texto[j] != ",":
                j += 1
            token = texto[i:j].strip()
            salida.append(None if token.upper() == "NULL" else token)
            i = j
    return salida


def leer() -> dict[str, list[dict[str, object]]]:
    tablas: dict[str, list[dict[str, object]]] = {}
    for linea in ORIGEN.read_text(encoding="utf-8").splitlines():
        m = INSERT.match(linea)
        if not m:
            continue
        columnas = [c.strip() for c in m.group(2).split(",")]
        fila = dict(zip(columnas, valores(m.group(3)), strict=True))
        tablas.setdefault(m.group(1), []).append(fila)
    return tablas


def cadena(v: object) -> str:
    return "null" if v is None else "'" + str(v).replace("'", "''") + "'"


def recortada(v: object) -> str:
    return "null" if v is None else cadena(str(v).strip())


def numero(v: object) -> str:
    return "null" if v is None else str(v)


def fecha(v: object) -> str:
    return "null" if v is None else f"timestamp {cadena(v)} at time zone 'Europe/Madrid'"


def insertar(tabla: str, columnas: list[str], filas: list[list[str]]) -> str:
    cuerpo = ",\n".join("    (" + ", ".join(f) + ")" for f in filas)
    return f"insert into {tabla} ({', '.join(columnas)}) values\n{cuerpo};\n"


def main() -> int:
    if not ORIGEN.is_file():
        print(f"No existe {ORIGEN}; prepara la copia con: bash tools/preparar-legacy.sh", file=sys.stderr)
        return 1
    t = leer()

    # Categorías: primero las raíces, para que el disparador de RULE-016 encuentre el padre.
    categorias = sorted(t["CATEGORY"], key=lambda f: (f["CATEGORY_OID"] is not None, int(f["OID"])))
    partes = [
        "-- 001 · Catálogo: datos migrados del legacy (FR-012, D07, research.md R9).\n"
        "-- GENERADO por tools/generar-datos-catalogo.py a partir de legacy/BookStore/WEB-INF/descr/sql/data.sql.\n"
        "-- No se edita a mano: una migración integrada no se modifica; las correcciones van en V4–V9.\n"
        "--\n"
        "-- Normalizaciones:\n"
        "--   * trim de ISBN, títulos, nombres de autor y de categoría (FR-013, RULE-013);\n"
        "--   * HIGHLIGHTED 0/1 → destacado false/true (RULE-028);\n"
        "--   * COVER y COVER_THUMBNAIL → /imagenes/libros/{id}.jpg y /imagenes/libros/{id}-mini.jpg (R10);\n"
        "--   * ADDED_ON (timestamp sin zona) → timestamptz interpretado en Europe/Madrid;\n"
        "--   * CATEGORY_RELATED_CATEGORY (CATEGORY_OID, CATEGORY_OID_2) → (categoria_id, relacionada_id);\n"
        "--   * los textos de comentarios y reseñas se copian tal cual (incluida la secuencia literal \\n).\n"
        "-- No se migran: AUTHORS_LIST (siempre vacía), RATING (vacía), BOOK_RELATED_BOOK (fuera de alcance),\n"
        "-- usuarios, grupos ni módulos (SEC-002).\n",
        insertar("categoria", ["id", "nombre", "padre_id"],
                 [[numero(f["OID"]), recortada(f["CATEGORY"]), numero(f["CATEGORY_OID"])] for f in categorias]),
        insertar("categoria_relacionada", ["categoria_id", "relacionada_id"],
                 [[numero(f["CATEGORY_OID"]), numero(f["CATEGORY_OID_2"])] for f in t["CATEGORY_RELATED_CATEGORY"]]),
        insertar("libro", ["id", "isbn", "titulo", "descripcion", "precio_lista", "descuento", "idioma", "paginas",
                           "publicado", "portada", "miniatura", "destacado", "categoria_id"],
                 [[numero(f["OID"]), recortada(f["ISBN"]), recortada(f["TITLE"]), cadena(f["DESCRIPTION"]),
                   numero(f["LIST_PRICE"]), numero(f["DISCOUNT"] or "0"), cadena(f["LANGUAGE"]), cadena(f["PAGES"]),
                   cadena(f["PUBLISHED"]),
                   cadena(f"/imagenes/libros/{f['OID']}.jpg") if f["COVER"] else "null",
                   cadena(f"/imagenes/libros/{f['OID']}-mini.jpg") if f["COVER_THUMBNAIL"] else "null",
                   "true" if str(f["HIGHLIGHTED"]) == "1" else "false", numero(f["CATEGORY_OID"])]
                  for f in sorted(t["BOOK"], key=lambda f: int(f["OID"]))]),
        insertar("autor", ["id", "nombre"],
                 [[numero(f["OID"]), recortada(f["NAME"])] for f in sorted(t["AUTHOR"], key=lambda f: int(f["OID"]))]),
        insertar("libro_autor", ["libro_id", "autor_id"],
                 [[numero(f["BOOK_OID"]), numero(f["AUTHOR_OID"])] for f in t["BOOK_AUTHOR"]]),
        insertar("comentario", ["id", "libro_id", "texto", "creado_en"],
                 [[numero(f["OID"]), numero(f["BOOK_OID"]), cadena(f["COMMENT"]), fecha(f["ADDED_ON"])]
                  for f in t["COMMENT"]]),
        insertar("resena_editorial", ["id", "libro_id", "revisor", "texto", "creada_en"],
                 [[numero(f["OID"]), numero(f["BOOK_OID"]), cadena(f["REVIEWER"]), cadena(f["REVIEW"]),
                   fecha(f["ADDED_ON"])] for f in t["EDITORIAL_REVIEW"]]),
    ]
    DESTINO.write_text("\n".join(partes), encoding="utf-8")
    recuento = {k: len(t[k]) for k in ("BOOK", "CATEGORY", "CATEGORY_RELATED_CATEGORY", "AUTHOR", "BOOK_AUTHOR",
                                         "COMMENT", "EDITORIAL_REVIEW")}
    print(f"Generado {DESTINO.relative_to(RAIZ)}: {recuento}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
