#!/usr/bin/env bash
# Empaqueta la entrega (F7, #11; enunciado, apartado 8): Proyecto2SDD_GXX.zip y Demo2SDD_GXX.zip en
# entrega/ (no se versiona). Responsable: aggg15; la comprobación en carpeta limpia es de abcb5-ua.
#
# Uso: bash tools/empaquetar-entrega.sh GXX [rama]      p. ej. G07; la rama por defecto es main.
#
# - El proyecto sale de un clon nuevo de la rama en GitHub (lo integrado, no la copia de trabajo),
#   con .git y sin legacy/; node_modules, target, build, .next y SECRETS.local.md no están en Git.
# - La demo sale de entrega/demo/ (vídeos .mp4, no versionados) y de docs/demo/ (página HTML de
#   apoyo, versionada), que se copia encima.
# - Comprueba los entregables 1–5 del apartado 8.1, que no entra nada prohibido y que los dos zip
#   juntos no pasan de 100 MB. Si algo falla, lo dice y termina con error.
set -euo pipefail
cd "$(dirname "$0")/.."
RAIZ=$(pwd)
GRUPO=${1:?Uso: bash tools/empaquetar-entrega.sh GXX [rama]}
RAMA=${2:-main}
[[ $GRUPO =~ ^G[0-9]{2}$ ]] || { echo "El grupo debe tener la forma GXX, p. ej. G07" >&2; exit 2; }
URL=$(git remote get-url origin)
SALIDA=$RAIZ/entrega
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
FALLOS=0
falla() { echo "  ✗ $*"; FALLOS=$((FALLOS + 1)); }
bien() { echo "  ✓ $*"; }
# comprimir ZIP CARPETA: con zip si está; si no (Git Bash en Windows no lo trae), con Python 3.
comprimir() {
  if command -v zip >/dev/null; then zip -q -r -X "$1" "$2"
  elif py=$(command -v python3 || command -v python); then "$py" -m zipfile -c "$1" "$2"
  else echo "Hace falta zip o Python 3 para crear $1" >&2; exit 2; fi
}

PROYECTO=Proyecto2SDD_$GRUPO
DEMO=Demo2SDD_$GRUPO
mkdir -p "$SALIDA"
rm -f "$SALIDA/$PROYECTO.zip" "$SALIDA/$DEMO.zip"

echo "== $PROYECTO.zip desde $RAMA de $URL"
git clone --quiet --branch "$RAMA" "$URL" "$TMP/$PROYECTO"
D=$TMP/$PROYECTO
echo "   commit $(git -C "$D" rev-parse --short HEAD) · etiquetas: $(git -C "$D" tag | tr '\n' ' ')"
rm -rf "$D/legacy"

echo "-- 1. analysis/BookStore/"
for f in ASSESSMENT.md BUSINESS_RULES.md DATA_OBJECTS.md ARCHITECTURE.mmd call-graph.mmd data-lineage.mmd \
         critical-path.mmd topology.json TOPOLOGY.html REPORT.html; do
  [[ -s $D/analysis/BookStore/$f ]] && bien "$f" || falla "falta analysis/BookStore/$f"
done

echo "-- 2. Aplicación lista para contenedor"
for f in backend frontend compose.yaml .env.example README.md backend/src/main/resources/db/migration; do
  [[ -e $D/$f ]] && bien "$f" || falla "falta $f"
done
n=$(find "$D/backend" "$D/frontend" -maxdepth 1 -name 'Dockerfile*' | wc -l | tr -d ' ')
[[ $n -ge 2 ]] && bien "Dockerfiles ($n)" || falla "faltan Dockerfiles de backend o frontend"
n=$(find "$D/backend/src/test" "$D/frontend/e2e" -type f | wc -l | tr -d ' ')
[[ $n -gt 0 ]] && bien "pruebas ($n ficheros)" || falla "no hay pruebas"

echo "-- 3. Spec Kit"
[[ -s $D/.specify/memory/constitution.md ]] && bien "constitución" || falla "falta .specify/memory/constitution.md"
for s in "$D"/specs/[0-9][0-9][0-9]-*/; do
  nombre=$(basename "$s"); faltan=""
  for f in spec.md plan.md research.md data-model.md contracts quickstart.md tasks.md analysis; do
    [[ -e $s/$f ]] || faltan="$faltan $f"
  done
  grep -q '^## Clarifications' "$s/spec.md" 2>/dev/null || faltan="$faltan Clarifications"
  [[ -z $faltan ]] && bien "$nombre" || falla "$nombre: falta$faltan"
done
echo "   especificaciones: $(ls -d "$D"/specs/[0-9][0-9][0-9]-*/ | xargs -n1 basename | tr '\n' ' ')"

echo "-- 4. Memoria, agrupamiento y trazabilidad"
for f in docs/memoria.md docs/agrupamiento.md docs/trazabilidad.md; do
  [[ -s $D/$f ]] && bien "$f" || falla "falta $f"
done
if grep -n -E 'pendiente|GXX' <(sed -n '/^## Portada/,/^## Repositorio/p' "$D/docs/memoria.md") >/dev/null; then
  falla "la portada de la memoria aún tiene datos pendientes"
fi
grep -q '_pendiente de completar_' "$D/docs/agrupamiento.md" && falla "faltan los nombres académicos en docs/agrupamiento.md"

echo "-- 5. Historial"
bien ".git con $(git -C "$D" rev-list --count HEAD) commits"

echo "-- Nada prohibido"
prohibido=$(cd "$D" && find . \( -name node_modules -o -name target -o -name build -o -name .next \
  -o -name legacy -o -name SECRETS.local.md -o -name '.env' \) -not -path './.git/*' | head)
[[ -z $prohibido ]] && bien "sin node_modules, target, build, .next, legacy/, .env ni SECRETS.local.md" \
  || falla "contiene: $prohibido"

(cd "$TMP" && comprimir "$SALIDA/$PROYECTO.zip" "$PROYECTO")

echo "== $DEMO.zip desde entrega/demo/ (vídeos) y docs/demo/ (página HTML, versionada)"
if [[ -d $D/docs/demo ]]; then mkdir -p "$SALIDA/demo" && cp -R "$D/docs/demo/." "$SALIDA/demo/"; fi
if compgen -G "$SALIDA/demo/*" >/dev/null; then
  n=$(find "$SALIDA/demo" -name '*.mp4' | wc -l | tr -d ' ')
  [[ $n -gt 0 ]] && bien "$n vídeos .mp4" || falla "no hay vídeos .mp4 en entrega/demo/"
  [[ -n $(find "$SALIDA/demo" -maxdepth 1 -name '*.html') ]] && bien "página HTML de apoyo" \
    || falla "falta la página HTML de apoyo en entrega/demo/"
  mkdir -p "$TMP/$DEMO" && cp -R "$SALIDA/demo/." "$TMP/$DEMO/"
  (cd "$TMP" && comprimir "$SALIDA/$DEMO.zip" "$DEMO")
else
  falla "entrega/demo/ está vacía: no se genera $DEMO.zip"
fi

echo "== Tamaño"
total=0
for z in "$SALIDA/$PROYECTO.zip" "$SALIDA/$DEMO.zip"; do
  [[ -f $z ]] || continue
  b=$(wc -c < "$z" | tr -d ' ')   # portable: stat -f es de BSD y en GNU falla
  total=$((total + b)); echo "   $(basename "$z"): $((b / 1024 / 1024)) MB ($b bytes)"
done
[[ $total -le $((100 * 1024 * 1024)) ]] && bien "total $((total / 1024 / 1024)) MB ≤ 100 MB" \
  || falla "total $((total / 1024 / 1024)) MB: pasa de 100 MB"

echo
if [[ $FALLOS -eq 0 ]]; then echo "Listo: entrega/$PROYECTO.zip y entrega/$DEMO.zip"; else
  echo "$FALLOS comprobaciones fallan: revisa la lista antes de entregar." >&2; exit 1; fi
