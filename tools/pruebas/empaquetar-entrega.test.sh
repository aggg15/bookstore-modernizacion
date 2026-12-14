#!/usr/bin/env bash
# Pruebas de tools/empaquetar-entrega.sh (F7, #11; revisión de abcb5-ua en #27): el zip del proyecto
# debe llevar .git aunque el zip del sistema se salte los ficheros ocultos, como Info-ZIP en Windows
# sin -S (git clone marca .git como oculto). Se simula ese zip con un envoltorio que excluye .git
# salvo con -S, y un Python que no funciona, delante en el PATH.
#
# Uso: bash tools/pruebas/empaquetar-entrega.test.sh      (sale con 1 si alguna falla)
#      SCRIPT=<otra copia del script> bash tools/pruebas/empaquetar-entrega.test.sh
set -uo pipefail
cd "$(dirname "$0")/../.."
SCRIPT=${SCRIPT:-tools/empaquetar-entrega.sh}
TMP=$(mktemp -d)
trap 'rm -rf "$TMP"' EXIT
FALLOS=0
ok() { echo "  ✓ $*"; }
ko() { echo "  ✗ $*"; FALLOS=$((FALLOS + 1)); }

# Funciones del script, sin ejecutarlo: desde la primera función auxiliar («# python_ok» o
# «# comprimir») hasta la línea de PROYECTO=. Se copian a un fichero porque el bash 3.2 de macOS no
# carga bien «source <(…)».
sed -n -E '/^# (python_ok|comprimir)/,/^PROYECTO=/p' "$SCRIPT" | sed '$d' > "$TMP/funciones.sh"
source "$TMP/funciones.sh"
declare -F comprimir >/dev/null || { echo "No se ha podido cargar comprimir() de $SCRIPT" >&2; exit 2; }

# Carpeta de prueba con un .git, como la de un clon.
mkdir -p "$TMP/P/.git" && echo "ref: refs/heads/main" > "$TMP/P/.git/HEAD" && echo hola > "$TMP/P/README.md"

# zip «de Windows»: se salta .git salvo con -S. Python roto: «python» y «python3» fallan.
REAL_ZIP=$(command -v zip || true)
mkdir -p "$TMP/bin-windows" "$TMP/bin-sin-python"
cat > "$TMP/bin-windows/zip" <<EOF
#!/usr/bin/env bash
# Como Info-ZIP para Windows: con -S incluye los ocultos; sin -S se los salta. El zip de Unix no
# conoce -S, así que se quita antes de llamarlo.
args=(); con_s=no
for a in "\$@"; do if [[ \$a == -S ]]; then con_s=si; else args+=("\$a"); fi; done
if [[ \$con_s == si ]]; then exec "$REAL_ZIP" "\${args[@]}"; fi
exec "$REAL_ZIP" "\${args[@]}" -x '*/.git/*'
EOF
printf '#!/bin/sh\nexit 1\n' > "$TMP/bin-sin-python/python3"
cp "$TMP/bin-sin-python/python3" "$TMP/bin-sin-python/python"
chmod +x "$TMP"/bin-*/*
lleva_git() { unzip -Z1 "$1" 2>/dev/null | grep -qx 'P/.git/HEAD'; }

echo "-- 1. Con Python, .git entra aunque el zip del sistema se lo salte"
rm -f "$TMP/1.zip"
(cd "$TMP" && PATH="$TMP/bin-windows:$PATH" comprimir "$TMP/1.zip" P) >/dev/null 2>&1
lleva_git "$TMP/1.zip" && ok "P/.git/HEAD está en el zip" || ko "el zip no lleva .git"

echo "-- 2. Sin Python, en Git Bash (OSTYPE=msys), el zip lleva -S y .git entra"
rm -f "$TMP/2.zip"
(cd "$TMP" && OSTYPE=msys PATH="$TMP/bin-sin-python:$TMP/bin-windows:$PATH" comprimir "$TMP/2.zip" P) >/dev/null 2>&1
lleva_git "$TMP/2.zip" && ok "P/.git/HEAD está en el zip" || ko "el zip no lleva .git"

echo "-- 3. La comprobación mira el zip generado, no el clon"
(cd "$TMP" && "$REAL_ZIP" -q -r -X "$TMP/sin-git.zip" P -x '*/.git/*')
if ! declare -F zip_tiene >/dev/null; then
  ko "no hay función zip_tiene para comprobar el contenido del zip"
else
  zip_tiene "$TMP/sin-git.zip" "P/.git/HEAD" && ko "da por bueno un zip sin .git" || ok "detecta un zip sin .git"
  zip_tiene "$TMP/1.zip" "P/.git/HEAD" && ok "acepta un zip con .git" || ko "rechaza un zip con .git"
fi

grep -q 'zip_tiene "\$SALIDA/\$PROYECTO.zip" "\$PROYECTO/.git/HEAD"' "$SCRIPT" \
  && ok "el script comprueba .git dentro de \$PROYECTO.zip" || ko "el script no comprueba .git dentro del zip generado"

echo "-- 4. Sin Python y con pipefail, zip_tiene encuentra .git en un zip grande (como el del proyecto)"
mkdir -p "$TMP/G/.git" && echo x > "$TMP/G/.git/HEAD"
for i in $(seq 1 3000); do echo "$i" > "$TMP/G/f$i.txt"; done
(cd "$TMP" && "$REAL_ZIP" -q -r -X "$TMP/grande.zip" G)
if declare -F zip_tiene >/dev/null; then
  (set -o pipefail; PATH="$TMP/bin-sin-python:$PATH" zip_tiene "$TMP/grande.zip" "G/.git/HEAD") \
    && ok "encuentra G/.git/HEAD entre 3000 entradas" || ko "no encuentra G/.git/HEAD (¿SIGPIPE con grep -q y pipefail?)"
else
  ko "no hay función zip_tiene"
fi

echo "-- 5. La demo lleva todos los vídeos que enlaza la página"
mkdir -p "$TMP/demo/videos" && touch "$TMP/demo/videos/001-HU1.mp4"
echo '<a href="videos/001-HU1.mp4">1</a> <a href="videos/002-HU1.mp4">2</a>' > "$TMP/demo/index.html"
if declare -F videos_que_faltan >/dev/null; then
  [[ "$(videos_que_faltan "$TMP/demo")" == "videos/002-HU1.mp4" ]] && ok "dice qué vídeo enlazado falta" \
    || ko "no detecta el vídeo enlazado que falta"
  touch "$TMP/demo/videos/002-HU1.mp4"
  [[ -z "$(videos_que_faltan "$TMP/demo")" ]] && ok "no dice nada si están todos" || ko "da por perdido un vídeo que está"
else
  ko "no hay función videos_que_faltan"
fi
grep -q 'faltan=$(videos_que_faltan "$SALIDA/demo")' "$SCRIPT" \
  && ok "el script lo comprueba en entrega/demo/" || ko "el script no comprueba los vídeos enlazados"

echo
[[ $FALLOS -eq 0 ]] && echo "Todas las pruebas pasan." || { echo "$FALLOS pruebas fallan."; exit 1; }
