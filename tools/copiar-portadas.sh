#!/usr/bin/env bash
# Copia las portadas y miniaturas del legacy a frontend/public/imagenes/libros/{id}.jpg y {id}-mini.jpg
# (001, research.md R10). Solo lee legacy/BookStore: no escribe en él (regla de oro).
# Uso: bash tools/copiar-portadas.sh
set -euo pipefail
raiz="$(cd "$(dirname "$0")/.." && pwd)"
legacy="$raiz/legacy/BookStore"
datos="$legacy/WEB-INF/descr/sql/data.sql"
destino="$raiz/frontend/public/imagenes/libros"
[ -f "$datos" ] || { echo "Falta $datos; ejecuta: bash tools/preparar-legacy.sh" >&2; exit 1; }
mkdir -p "$destino"

# (OID, COVER_THUMBNAIL, COVER) de cada INSERT INTO APP.BOOK, con el mismo analizador que genera V2.
python3 -I - "$datos" <<'PY' | while IFS=$'\t' read -r id mini portada; do
import importlib.util, sys, pathlib
ruta = pathlib.Path(sys.argv[1]).resolve().parents[4].parent / "tools" / "generar-datos-catalogo.py"
spec = importlib.util.spec_from_file_location("generador", ruta)
g = importlib.util.module_from_spec(spec); spec.loader.exec_module(g)
for f in g.leer()["BOOK"]:
    print(f["OID"], f["COVER_THUMBNAIL"] or "", f["COVER"] or "", sep="\t")
PY
  [ -n "$portada" ] && cp "$legacy/$portada" "$destino/$id.jpg"
  [ -n "$mini" ] && cp "$legacy/$mini" "$destino/$id-mini.jpg"
done
echo "Copiadas $(find "$destino" -name '*.jpg' | wc -l | tr -d ' ') imágenes en ${destino#"$raiz"/} ($(du -sh "$destino" | cut -f1))."
