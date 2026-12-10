# Guía de validación: Carrito · artículos e importes

Comprueba de principio a fin que 003 funciona. El contrato está en
[contracts/carrito.openapi.yaml](contracts/carrito.openapi.yaml) y el modelo en
[data-model.md](data-model.md).

## Requisitos previos

- Docker; JDK 25 y Node.js 24 para las pruebas locales; `curl` y `jq`.
- Rama `003-carrito-articulos` con 001 ya integrado (research R1).
- `cp .env.example .env`, con una contraseña propia.

## 1. Pruebas automáticas

```bash
cd backend && ./mvnw verify          # incluye las pruebas RULE-004…RULE-029 del carrito
cd frontend && npm test              # unitarias
E2E_BASE_URL=http://localhost:8000 npm run e2e   # con la pila arrancada (sección 2)
```

Todas en verde. Los nombres de las pruebas del carrito empiezan por su `RULE-xxx` o `FR-xxx`.

## 2. Arranque de la pila

```bash
docker compose up -d --build --wait
```

Flyway aplica V20 al arrancar el backend.

## 3. Recorrido por la API (con `curl` y `jq`)

Se usan un tarro de cookies (`CARRITO` y `XSRF-TOKEN`) y la cabecera CSRF:

```bash
API=http://localhost:8000/api; T=$(mktemp)
curl -s -c $T -b $T $API/carrito | jq -c '{unidades, total}'          # {"unidades":0,"total":"0.00"}
X=$(awk '/XSRF-TOKEN/{print $7}' $T)
m() { curl -s -c $T -b $T -H "X-XSRF-TOKEN: $X" -H 'Content-Type: application/json' "$@"; }
```

| Comprobación | Orden | Resultado esperado |
|---|---|---|
| Añadir el libro 1 × 2 (RULE-004, RULE-019, RULE-020) | `m -X POST $API/carrito/lineas -d '{"libroId":1,"cantidad":2}' \| jq -c '.lineas[0] \| [.importeUnitario,.cantidad,.importeLinea]'` | `["26.67",2,"53.34"]` |
| Añadir el libro 2 × 1 (RULE-005) | `m -X POST $API/carrito/lineas -d '{"libroId":2,"cantidad":1}' \| jq -c '[.unidades,.total]'` | `[3,"116.42"]` |
| Repetir el libro 1 × 3 (FR-005) | `m -X POST $API/carrito/lineas -d '{"libroId":1,"cantidad":3}' \| jq -c '[(.lineas\|length), .lineas[0].cantidad]'` | `[2,5]` |
| Libro 11 × 2 (D06) | `m -X POST $API/carrito/lineas -d '{"libroId":11,"cantidad":2}' \| jq -r '.lineas[-1].importeLinea'` | `110.30` |
| Cantidad 0, −3 y 100 (RULE-009) | `m -X POST $API/carrito/lineas -d '{"libroId":4,"cantidad":0}' -o /dev/null -w '%{http_code}'` (y con −3 y 100) | `400` las tres; el carrito no cambia |
| «+» y «−» (RULE-021) | `L=$(m $API/carrito \| jq '.lineas[1].id'); m -X POST $API/carrito/lineas/$L/incremento \| jq '.lineas[1].cantidad'` y después `…/decremento` | `2` y después `1` |
| «−» en 1 quita la línea | `m -X POST $API/carrito/lineas/$L/decremento \| jq '.lineas\|length'` | una línea menos |
| Sin CSRF (FR-014) | `curl -s -b $T -X DELETE $API/carrito/lineas/$L -o /dev/null -w '%{http_code}'` | `403` |
| Línea de otro visitante (RULE-022) | `curl -s -X POST $API/carrito/lineas/$L/incremento -o /dev/null -w '%{http_code}'` (sin cookies) | `403` (sin CSRF) o `404` (con el CSRF de otra sesión); nunca 200 |
| Vaciar (RULE-005) | `DELETE` de cada línea | `{"unidades":0,"total":"0.00"}` |

## 4. Reinicio del servidor (FR-013, SC-004)

```bash
m -X POST $API/carrito/lineas -d '{"libroId":22,"cantidad":1}' | jq -c '[.unidades,.total]'
docker compose restart backend && docker compose up -d --wait
curl -s -b $T $API/carrito | jq -c '[.unidades,.total]'    # el mismo resultado que antes del reinicio
```

## 5. Recorrido por la interfaz

1. Abrir la ficha de un libro (002). Aparece «Añadir al carrito» con cantidad 1. Al añadir, se ve la
   confirmación con enlace a «Mi carrito», y la cabecera muestra «Mi carrito» con el número 1.
2. En `/carrito` se ve la línea con su importe unitario, la cantidad, el importe de la línea y el
   total.
3. Probar «+», «−», escribir 5 y «Quitar». Los importes se actualizan y se anuncian. Al quitar la
   última línea se ve «Tu carrito está vacío», con total 0,00 €, y el indicador desaparece.
4. Hacerlo todo solo con el teclado y a 375 px de ancho (FR-018).

## 6. Datos (V20)

```sql
select count(*) from carrito;                         -- un carrito por cada visitante que ha añadido algo
select carrito_id, libro_id, count(*) from linea_carrito
 group by 1, 2 having count(*) > 1;                   -- ninguna fila: una línea por libro
```
