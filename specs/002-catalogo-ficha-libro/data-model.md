# Modelo de datos (fase 1): Catálogo · Ficha de libro

Los nombres de tablas y columnas de 001 son orientativos hasta que se integre su migración V1–V9; si
cambian, se ajustan aquí y en las consultas, sin cambiar el comportamiento.

## Entidades que lee 002 (las crea 001, V1–V9)

### Libro (`libro`, legacy `APP.BOOK`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | bigint, PK | OID del legacy |
| isbn | varchar(13) NOT NULL UNIQUE | `trim` en la migración; 10 caracteres en los 60 libros (RULE-013, RULE-014) |
| titulo | varchar(255) NOT NULL | RULE-014 |
| descripcion | text | hasta 10.000 caracteres en el legacy |
| precio_lista | numeric(10,2) NOT NULL, CHECK ≥ 0 | RULE-001, RULE-014 |
| descuento | numeric(5,2) NOT NULL DEFAULT 0, CHECK 0–100 | porcentaje (RULE-001, RULE-014) |
| idioma, paginas, publicado | varchar | texto libre en el legacy; se muestran tal cual (FR-001) |
| portada, miniatura | varchar | ruta de la imagen |
| destacado | boolean | RULE-028 (001) |
| categoria_id | bigint NULL, FK categoría | puede ser nulo (RULE-025) |

**Derivados (no se guardan)**: `precio_venta` y `ahorro` (research R1).

### Autor (`autor`) y relación `libro_autor`

- `autor(id, nombre)`; `libro_autor(libro_id, autor_id)`, PK compuesta. 69 autores y 70 relaciones en
  la semilla. Se ordenan por `nombre` (FR-009).

### Comentario (`comentario`, legacy `APP.COMMENT`)

| Campo | Tipo | Reglas |
|---|---|---|
| id | bigint, PK | |
| libro_id | bigint NOT NULL, FK libro | |
| texto | text NOT NULL, CHECK longitud 1–10.000 | RULE-012 |
| creado_en | timestamptz NOT NULL | fecha del servidor (RULE-012) |
| **autor_id** | bigint NULL, **sin FK** | lo añade **V10**; nulo en los 88 migrados (research R5) |

### Reseña editorial (`resena_editorial`, legacy `APP.EDITORIAL_REVIEW`)

`id`, `libro_id` (FK), `revisor`, `texto`, `creada_en`. Solo lectura (FR-014, FR-015). 60 en la semilla,
una por libro.

## Entidad nueva de 002 (V10)

### Valoración (`valoracion`)

| Campo | Tipo | Reglas |
|---|---|---|
| libro_id | bigint NOT NULL, FK libro | |
| usuario_id | bigint NOT NULL, sin FK | identificador del usuario de 004 (research R5) |
| valor | smallint NOT NULL, CHECK 1–5 | RULE-011 |
| actualizada_en | timestamptz NOT NULL | |
| PK | (libro_id, usuario_id) | un voto por usuario y libro (RULE-006) |

**Media**: `round(avg(valor), 1)` y `count(*)` por libro, al leer.

## Migraciones de 002 (rango V10–V19)

- `V10__ficha_valoraciones_y_autor_comentario.sql`: crea `valoracion`; añade `comentario.autor_id`.
- `V11__catalogo_restricciones_libro.sql`: solo si 001 no deja las restricciones de RULE-014; se avisa
  en la PR porque toca la tabla `libro` de 001.

## Objetos de la API

Ver [contracts/ficha-libro.openapi.yaml](contracts/ficha-libro.openapi.yaml). Los importes viajan como
cadenas decimales con dos decimales («26.67»); el descuento, como cadena («11.10»).
