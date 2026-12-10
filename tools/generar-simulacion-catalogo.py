#!/usr/bin/env python3
"""Genera los datos del doble de la API que usan las pruebas Playwright, a partir de la semilla del legacy.

Lee legacy/BookStore/WEB-INF/descr/sql/data.sql (sin escribir en legacy/) y escribe
frontend/e2e/doble-api/datos-catalogo.json con categorías, relaciones, autores y libros.
Aplica las mismas normalizaciones que la migración de 001 (trim de ISBN, títulos y nombres) y el
precio de venta de D06 (BigDecimal equivalente: Decimal, 2 decimales, HALF_UP).

Solo sirve para probar las pantallas antes de que exista el backend: no va en la imagen ni es una
fuente de datos de la aplicación (T041 de 001).

Uso: python3 tools/generar-simulacion-catalogo.py [ruta/data.sql] [salida.json]
"""

import json
import re
import sys
from decimal import ROUND_HALF_UP, Decimal
from pathlib import Path

RAIZ = Path(__file__).resolve().parent.parent
ENTRADA = Path(sys.argv[1]) if len(sys.argv) > 1 else RAIZ / "legacy/BookStore/WEB-INF/descr/sql/data.sql"
SALIDA = Path(sys.argv[2]) if len(sys.argv) > 2 else RAIZ / "frontend/e2e/doble-api/datos-catalogo.json"


def valores(texto):
    """Separa la lista de valores de un INSERT respetando las cadenas entre comillas simples."""
    salida, actual, en_cadena, i = [], "", False, 0
    es_cadena = False
    while i < len(texto):
        c = texto[i]
        if en_cadena:
            if c == "'" and texto[i + 1 : i + 2] == "'":
                actual += "'"
                i += 1
            elif c == "'":
                en_cadena = False
            else:
                actual += c
        elif c == "'":
            en_cadena = es_cadena = True
        elif c == ",":
            salida.append(actual if es_cadena else actual.strip())
            actual, es_cadena = "", False
        elif not (c.isspace() and not actual):
            actual += c
        i += 1
    salida.append(actual if es_cadena else actual.strip())
    return [None if v == "NULL" else v for v in salida]


def filas(sql, tabla):
    patron = re.compile(rf"^INSERT INTO \"?APP\"?\.\"?{tabla}\"? \(([^)]*)\) VALUES \((.*)\);\s*$", re.M)
    for m in patron.finditer(sql):
        columnas = [c.strip().strip('"') for c in m.group(1).split(",")]
        yield dict(zip(columnas, valores(m.group(2))))


def precio_venta(lista, descuento):
    lista, descuento = Decimal(lista), Decimal(descuento or "0")
    return (lista - lista * descuento / 100).quantize(Decimal("0.01"), rounding=ROUND_HALF_UP)


def main():
    sys.stdout.reconfigure(encoding="utf-8")  # consolas de Windows (cp932, cp1252)
    sql = ENTRADA.read_text(encoding="utf-8", errors="replace")

    categorias = [
        {"id": int(f["OID"]), "nombre": f["CATEGORY"].strip(), "padreId": int(f["CATEGORY_OID"]) if f["CATEGORY_OID"] else None}
        for f in filas(sql, "CATEGORY")
    ]
    relaciones = [[int(f["CATEGORY_OID"]), int(f["CATEGORY_OID_2"])] for f in filas(sql, "CATEGORY_RELATED_CATEGORY")]
    autores = {int(f["OID"]): f["NAME"].strip() for f in filas(sql, "AUTHOR")}
    autores_de = {}
    for f in filas(sql, "BOOK_AUTHOR"):
        autores_de.setdefault(int(f["BOOK_OID"]), []).append(int(f["AUTHOR_OID"]))

    libros = []
    for f in filas(sql, "BOOK"):
        oid = int(f["OID"])
        libros.append(
            {
                "id": oid,
                "titulo": f["TITLE"].strip(),
                "isbn": f["ISBN"].strip(),
                "autores": sorted(({"id": a, "nombre": autores[a]} for a in autores_de.get(oid, [])), key=lambda a: a["nombre"]),
                "precioVenta": str(precio_venta(f["LIST_PRICE"], f["DISCOUNT"])),
                "destacado": f.get("HIGHLIGHTED") == "1",
                "categoriaId": int(f["CATEGORY_OID"]) if f.get("CATEGORY_OID") else None,
            }
        )

    datos = {
        "origen": "legacy/BookStore/WEB-INF/descr/sql/data.sql (generado por tools/generar-simulacion-catalogo.py)",
        "categorias": sorted(categorias, key=lambda c: c["id"]),
        "relaciones": relaciones,
        "libros": sorted(libros, key=lambda l: l["id"]),
    }
    SALIDA.parent.mkdir(parents=True, exist_ok=True)
    SALIDA.write_text(json.dumps(datos, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    print(
        f"{len(categorias)} categorías, {len(relaciones)} relaciones, {len(autores)} autores, "
        f"{len(libros)} libros ({sum(l['destacado'] for l in libros)} destacados) → {SALIDA.relative_to(RAIZ)}"
    )


if __name__ == "__main__":
    main()
