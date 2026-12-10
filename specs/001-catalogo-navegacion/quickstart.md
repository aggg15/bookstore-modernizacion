# Guía de validación: Catálogo · navegación, categorías y búsqueda

Esta guía sirve para comprobar de principio a fin que 001 funciona. El contrato está en
[contracts/catalogo.openapi.yaml](contracts/catalogo.openapi.yaml) y los datos en
[data-model.md](data-model.md). Los valores esperados salen de los datos del legacy.

## Requisitos previos

- Docker en marcha. Las pruebas de integración usan Testcontainers con `postgres:18.7-alpine3.25`.
- JDK 25 y Node.js 24 LTS para ejecutar fuera de contenedores (`CONTRIBUTING.md`).
- `cp .env.example .env`. Las variables las define `abcb5-ua` junto con `compose.yaml`.

## 1. Pruebas automáticas

```bash
cd backend && ./mvnw verify      # JUnit, Testcontainers y la prueba de límites entre módulos
cd frontend && npm test          # Vitest
cd frontend && npm run e2e       # Playwright con axe en 375, 768 y 1280 px (con la pila arrancada)
```

Resultado esperado: todo en verde. Las pruebas de las reglas aparecen con su identificador
(`RULE-016 …`, `RULE-017 …`, `RULE-027 …`, `RULE-028 …`…).

## 2. Arranque de la pila

```bash
cp .env.example .env             # y poner una contraseña propia
docker compose up -d --build --wait
docker compose ps                # los 4 servicios «healthy»
```

Flyway aplica V1–V3 al arrancar el backend. La API queda en `http://localhost:8000/api` (`PUERTO_WEB`
en `.env`); Actuator y OpenAPI no se publican a través del proxy.

## 3. Comprobaciones de la API (con `curl` y `jq`)

| Comprobación | Orden | Resultado esperado |
|---|---|---|
| Árbol de categorías (FR-001) | `curl -s $API/catalogo/categorias \| jq '[.[].nombre]'` | `["Arts & Entertainment","Business & Technology","Fiction","Nonfiction"]` |
| Subcategorías de la 1 | `… \| jq '.[0].subcategorias \| map(.nombre)'` | `["Architecture","Art","Graphic Design"]` |
| Libros de «Art» (FR-003) | `curl -s $API/catalogo/categorias/9/libros \| jq '.totalElementos, (.elementos[0].titulo)'` | `6` y `"Collage Unleashed"` |
| Raíz con libros (FR-004) | `curl -s $API/catalogo/categorias/1/libros \| jq .totalElementos` | `18` (3 subcategorías × 6) |
| Relacionadas de «Art» (FR-006) | `curl -s $API/catalogo/categorias/9 \| jq '.relacionadas \| map(.nombre)'` | `["Architecture","Graphic Design","History"]` |
| Sin relacionadas | `curl -s $API/catalogo/categorias/1 \| jq .relacionadas` | `[]` |
| Destacados (FR-002) | `curl -s $API/catalogo/destacados \| jq 'map(.titulo)'` | los 6 títulos del escenario 1 de la historia 2, en ese orden |
| Precio en el listado (FR-005, D06) | `curl -s "$API/catalogo/libros?q=mcmorrough" \| jq '.elementos[0].precioVenta'` | `"26.67"` |
| Búsqueda por título | `curl -s "$API/catalogo/libros?q=CARAVAGGIO" \| jq '.elementos \| map(.titulo)'` | `["The Lost Painting: The Quest for a Caravaggio Masterpiece"]` |
| Búsqueda por ISBN | `curl -s "$API/catalogo/libros?q=0471" \| jq .totalElementos` | `1` |
| Comodines literales (FR-009) | `curl -s "$API/catalogo/libros?q=%25" \| jq .totalElementos` | `0` |
| Búsqueda vacía | `curl -s "$API/catalogo/libros" \| jq '.totalElementos, .totalPaginas'` | `60` y `6` |
| Categoría inexistente | `curl -si $API/catalogo/categorias/99` | `404` con `Content-Type: application/problem+json` |
| Solo lectura (RULE-017) | `curl -si -X DELETE $API/catalogo/categorias/9` | `403` o `405`; después, `GET` de la 9 sigue respondiendo 200 |

## 4. Recorrido por la interfaz

1. Abrir `/`: la portada muestra las 4 raíces con sus subcategorías y el bloque de 6 destacados, cada
   uno con título, autores, precio y miniatura.
2. Elegir «Arts & Entertainment» → «Art»: la dirección pasa a `/categorias/9` y aparecen 6 libros y 3
   relacionadas.
3. Recargar la página y abrirla en una ventana nueva: se ve lo mismo (FR-019). Atrás vuelve a la
   portada.
4. Buscar «caravaggio»: la dirección es `/buscar?q=caravaggio` y aparece un resultado.
5. Hacer todo lo anterior solo con el teclado y con 375 px de ancho (FR-018).

## 5. Datos migrados (SC-002)

```sql
select count(*) from libro;                  -- 60
select count(*) from categoria;              -- 14
select count(*) from categoria_relacionada;  -- 23
select count(*) from autor;                  -- 69
select count(*) from libro
 where isbn <> trim(isbn) or titulo <> trim(titulo);   -- 0
```
