#!/usr/bin/env bash
# Prepara la copia de solo lectura del legacy en legacy/BookStore y comprueba que es idéntica
# a la que usa el resto del grupo (tools/legacy-BookStore.sha256).
#
#   bash tools/preparar-legacy.sh [carpeta-origen]
#
# carpeta-origen: la carpeta BookStore descargada de Moodle (por defecto
# Contexto/BookStoreNuevoOpencode). Si legacy/BookStore ya existe, solo se verifica.
# El legacy no se versiona (59 MB, no va en el zip); se copia en cada clon.
set -euo pipefail

raiz="$(cd "$(dirname "$0")/.." && pwd)"
destino="$raiz/legacy/BookStore"
manifiesto="$raiz/tools/legacy-BookStore.sha256"
origen="${1:-$raiz/Contexto/BookStoreNuevoOpencode}"

if command -v sha256sum >/dev/null 2>&1; then
    sumar() { sha256sum "$@"; }
else
    sumar() { shasum -a 256 "$@"; }
fi

# El sha256sum de Git for Windows escribe en modo binario («hash *./ruta»); se normaliza al
# modo texto del manifiesto («hash  ./ruta») para que la salida sea la misma en todos los sistemas.
calcular() {
    (cd "$destino" && find . -type f ! -name '.DS_Store' | LC_ALL=C sort | while IFS= read -r f; do sumar "$f"; done) \
        | sed 's/^\([0-9a-f]\{64\}\) \*/\1  /'
}

if [ ! -d "$destino" ]; then
    if [ ! -d "$origen/WEB-INF" ]; then
        echo "No encuentro el legacy en '$origen' (falta WEB-INF/)." >&2
        echo "Uso: bash tools/preparar-legacy.sh <carpeta BookStore de Moodle>" >&2
        exit 1
    fi
    mkdir -p "$raiz/legacy"
    # Copia sin .DS_Store, conservando fechas y sin seguir enlaces fuera del árbol.
    if command -v rsync >/dev/null 2>&1; then
        rsync -a --exclude '.DS_Store' "$origen/" "$destino/"
    else
        # Git Bash (Windows) no trae rsync.
        mkdir -p "$destino"
        cp -a "$origen/." "$destino/"
        find "$destino" -type f -name '.DS_Store' -delete
    fi
    echo "Copiado: $origen -> legacy/BookStore"
fi

if [ "${GENERAR_MANIFIESTO:-0}" = "1" ]; then
    calcular > "$manifiesto"
    echo "Manifiesto generado: tools/legacy-BookStore.sha256 ($(wc -l < "$manifiesto" | tr -d ' ') ficheros)"
    exit 0
fi

if [ ! -f "$manifiesto" ]; then
    echo "Falta tools/legacy-BookStore.sha256: no puedo verificar la copia." >&2
    exit 1
fi

if diff -q <(calcular) "$manifiesto" >/dev/null; then
    echo "legacy/BookStore verificado: $(wc -l < "$manifiesto" | tr -d ' ') ficheros idénticos al manifiesto del grupo."
else
    echo "legacy/BookStore NO coincide con el manifiesto del grupo. Diferencias:" >&2
    diff <(calcular) "$manifiesto" | head -20 >&2
    echo "No lo corrijas a mano: borra legacy/BookStore y vuelve a copiarlo desde el original de Moodle." >&2
    exit 1
fi
