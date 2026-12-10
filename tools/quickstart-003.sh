#!/usr/bin/env bash
# Guía de validación de 003 (specs/003-carrito-articulos/quickstart.md, T036) contra una pila de compose
# ya levantada con: docker compose -p bs-t036 --env-file <fichero> up -d --build --wait (PUERTO_WEB=18010).
# Uso: tools/quickstart-003.sh <fichero .env de esa pila> > docs/evidencias/003-quickstart.txt
# Necesita curl, jq y bc. No toca legacy/ ni otras instancias.
set -u
export LC_NUMERIC=C
P=bs-t036; ENVF=$1; API=http://localhost:18010/api; T=$(mktemp)
dc() { docker compose -p $P --env-file "$ENVF" "$@"; }
echo "# 003 · quickstart (T036) contra la pila de compose.yaml: proxy → frontend y backend → PostgreSQL 18."
echo "# Ejecutado el $(date '+%Y-%m-%d %H:%M %Z') en una instancia desechable (PUERTO_WEB=18010, proyecto $P)."
echo "# Commit: $(git rev-parse --short HEAD). Estado de los servicios:"
dc ps --format '#   {{.Service}}: {{.Status}}'
echo
echo "## 3. Recorrido por la API (a través del proxy)"
echo
m() { curl -s -c $T -b $T -H "X-XSRF-TOKEN: $X" -H 'Content-Type: application/json' "$@"; }
paso() { echo "\$ $1"; }
t() { curl -s -o /dev/null -w '%{time_total}' -c $T -b $T -H "X-XSRF-TOKEN: $X" -H 'Content-Type: application/json' "$@"; }
paso "GET /carrito sin cookies (emite CARRITO y XSRF-TOKEN)"
curl -s -c $T -b $T $API/carrito | jq -c '{unidades, total}'
X=$(awk '/XSRF-TOKEN/{print $7}' $T)
grep -q "CARRITO" $T && echo "cookies: CARRITO y XSRF-TOKEN recibidas"
echo
paso "RULE-004 RULE-019 RULE-020 · añadir libro 1 × 2"
m -X POST $API/carrito/lineas -d '{"libroId":1,"cantidad":2}' | jq -c '.lineas[0] | [.importeUnitario,.cantidad,.importeLinea]'
paso "RULE-005 · añadir libro 2 × 1"
m -X POST $API/carrito/lineas -d '{"libroId":2,"cantidad":1}' | jq -c '[.unidades,.total]'
paso "FR-005 · repetir libro 1 × 3 (líneas, cantidad del libro 1)"
m -X POST $API/carrito/lineas -d '{"libroId":1,"cantidad":3}' | jq -c '[(.lineas|length), .lineas[0].cantidad]'
paso "D06 · libro 11 × 2 (el legacy mostraba 110.31)"
m -X POST $API/carrito/lineas -d '{"libroId":11,"cantidad":2}' | jq -r '.lineas[-1].importeLinea'
for c in 0 -3 100; do
  paso "RULE-009 · cantidad $c"
  m -X POST $API/carrito/lineas -d "{\"libroId\":4,\"cantidad\":$c}" -o /dev/null -w '%{http_code}\n'
done
paso "RULE-009 · el carrito no ha cambiado (líneas, unidades, total)"
m $API/carrito | jq -c '[(.lineas|length), .unidades, .total]'
L=$(m $API/carrito | jq '.lineas[1].id')
paso "RULE-021 · «+» sobre el libro 2 y después «−»"
m -X POST $API/carrito/lineas/$L/incremento | jq '.lineas[1].cantidad'
m -X POST $API/carrito/lineas/$L/decremento | jq '.lineas[1].cantidad'
paso "RULE-021 · «−» en 1 quita la línea (líneas antes y después)"
m $API/carrito | jq '.lineas|length'
m -X POST $API/carrito/lineas/$L/decremento | jq '.lineas|length'
L1=$(m $API/carrito | jq '.lineas[0].id')
paso "FR-011 · escribir la cantidad 5 en el libro 1 (cantidad, importe)"
m -X PUT $API/carrito/lineas/$L1/cantidad -d '{"cantidad":5}' | jq -c '[.lineas[0].cantidad, .lineas[0].importeLinea]'
paso "FR-014 · DELETE sin cabecera CSRF"
curl -s -b $T -X DELETE $API/carrito/lineas/$L1 -o /dev/null -w '%{http_code}\n'
paso "RULE-022 · otro visitante (sin cookies) sobre una línea ajena"
curl -s -X POST $API/carrito/lineas/$L1/incremento -o /dev/null -w '%{http_code}\n'
T2=$(mktemp); curl -s -c $T2 $API/carrito >/dev/null; X2=$(awk '/XSRF-TOKEN/{print $7}' $T2)
paso "RULE-022 · otro visitante, con su propio CSRF, sobre una línea ajena"
curl -s -b $T2 -H "X-XSRF-TOKEN: $X2" -X POST $API/carrito/lineas/$L1/incremento | jq -c '[.status, .title]'
paso "RULE-022 · el otro visitante ve su carrito vacío"
curl -s -b $T2 $API/carrito | jq -c '[.unidades, .total]'
echo
echo "## 4. Reinicio del servidor (FR-013, SC-004)"
echo
paso "antes del reinicio (unidades, total)"
m $API/carrito | jq -c '[.unidades,.total]'
paso "docker compose restart backend"
dc restart backend >/dev/null 2>&1 && dc up -d --wait >/dev/null 2>&1 && dc ps backend --format '{{.Service}}: {{.Status}}'
paso "después del reinicio, misma cookie (unidades, total)"
curl -s -b $T $API/carrito | jq -c '[.unidades,.total]'
echo
echo "## 5. Vaciar el carrito (RULE-005)"
echo
for id in $(m $API/carrito | jq '.lineas[].id'); do m -X DELETE $API/carrito/lineas/$id >/dev/null; done
paso "tras quitar todas las líneas"
m $API/carrito | jq -c '{unidades,total}'
echo
echo "## SC-002 · tiempos de respuesta (s) a través del proxy, 20 repeticiones de cada operación"
echo
m -X POST $API/carrito/lineas -d '{"libroId":3,"cantidad":1}' >/dev/null
L3=$(m $API/carrito | jq '.lineas[0].id')
for op in "GET" "POST-lineas" "incremento" "decremento" "PUT-cantidad"; do
  max=0; tot=0
  for i in $(seq 20); do
    case $op in
      GET) v=$(t $API/carrito);;
      POST-lineas) v=$(t -X POST $API/carrito/lineas -d '{"libroId":3,"cantidad":1}'); m -X PUT $API/carrito/lineas/$L3/cantidad -d '{"cantidad":1}' >/dev/null;;
      incremento) v=$(t -X POST $API/carrito/lineas/$L3/incremento);;
      decremento) v=$(t -X POST $API/carrito/lineas/$L3/decremento); m -X PUT $API/carrito/lineas/$L3/cantidad -d '{"cantidad":20}' >/dev/null;;
      PUT-cantidad) v=$(t -X PUT $API/carrito/lineas/$L3/cantidad -d '{"cantidad":7}');;
    esac
    tot=$(echo "$tot + $v" | bc -l); max=$(echo "if ($v > $max) $v else $max" | bc -l)
  done
  printf '%-13s media %.3f · máximo %.3f\n' "$op" "$(echo "$tot / 20" | bc -l)" "$max"
done
max=0; L4=$(m $API/carrito | jq '.lineas[0].id')
v=$(t -X DELETE $API/carrito/lineas/$L4); printf '%-13s %.3f (una vez)\n' "DELETE" "$v"
echo
echo "## 6. Datos (V20)"
echo
paso "select carrito_id, libro_id, count(*) from linea_carrito group by 1, 2 having count(*) > 1"
dc exec -T db psql -U "$(grep ^POSTGRES_USER "$ENVF" | cut -d= -f2)" -d bookstore -tA -c "select count(*) from (select carrito_id, libro_id from linea_carrito group by 1, 2 having count(*) > 1) d" | sed 's/^/filas duplicadas: /'
paso "select version, description from flyway_schema_history"
dc exec -T db psql -U "$(grep ^POSTGRES_USER "$ENVF" | cut -d= -f2)" -d bookstore -tA -c "select version || ' ' || description from flyway_schema_history order by installed_rank"
paso "la base de datos no guarda el valor de la cookie: longitud del propietario"
dc exec -T db psql -U "$(grep ^POSTGRES_USER "$ENVF" | cut -d= -f2)" -d bookstore -tA -c "select distinct length(propietario_hash) from carrito"
rm -f $T $T2
