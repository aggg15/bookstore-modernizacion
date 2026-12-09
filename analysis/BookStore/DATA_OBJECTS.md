# Objetos de datos de BookStore: Catálogo y Carrito

Registros que usan las reglas de [BUSINESS_RULES.md](BUSINESS_RULES.md). Sale de `modernize-extract-rules`
(2026-12-03). Fuentes:

- `WEB-INF/classes/datamodel.xml` (entidades y duración);
- `WEB-INF/classes/com/webratio/webapp/**/*.hbm.xml` (columnas y tipos);
- `WEB-INF/descr/sql/structure.sql` y `WEB-INF/classes/session_vdb.prepare.sql` (tablas y vistas derivadas).

Rutas relativas a `legacy/BookStore`. Los atributos marcados «derivado» no se guardan: los calcula una vista
SQL en cada consulta.

## Catálogo (base Derby `db5`, persistente)

### Book — tabla `BOOK`
Ubicación: `WEB-INF/classes/com/webratio/webapp/Book.hbm.xml:5-79`, `WEB-INF/descr/sql/structure.sql:34-50`.

| Campo | Tipo legacy | Notas | Reglas |
|---|---|---|---|
| `oid` | integer, PK | único campo NOT NULL | RULE-014 |
| `isbn` | varchar(255) | formulario: exactamente 10 caracteres; sin UNIQUE; 41 de 60 en la semilla con espacio final | RULE-013, RULE-014, RULE-027 |
| `title` | varchar(255) | obligatorio en el formulario | RULE-013, RULE-027, RULE-028 |
| `description` | clob(10000) | obligatorio en el formulario | RULE-013 |
| `listPrice` | double | obligatorio en el formulario, sin rango | RULE-001, RULE-002, RULE-013 |
| `discount` | double | porcentaje (÷ 100); opcional; sin rango; semilla 1,25–56,5 | RULE-001, RULE-013, RULE-026 |
| `price` | double, **derivado** | `BOOK_PRICE_VIEW`: lista − lista × descuento / 100 | RULE-001, RULE-020 |
| `saving` | double, **derivado** | `BOOK_SAVING_VIEW`: lista − precio | RULE-002, RULE-003 |
| `rating` | integer | NULL en la semilla; semisuma con la nota anterior | RULE-006, RULE-011 |
| `highlighted` | smallint (Boolean) | destacados en la portada | RULE-028 |
| `language`, `pages`, `published` | varchar(255) | texto libre, obligatorios en el formulario | RULE-013 |
| `authorsList` | varchar(255) | texto con los autores; se busca con «contiene» | RULE-013, RULE-027 |
| `cover`, `coverThumbnail` | varchar(255) (ruta a fichero) | portada obligatoria al crear | RULE-013, RULE-020 |
| `# comments`, `# rewiews` | integer, **derivado** | `BOOK_COMMENTS_VIEW`, `BOOK_REWIEWS_VIEW` | RULE-008 |
| → `category` | FK `CATEGORY_OID` | una sola categoría; en la semilla, siempre una subcategoría | RULE-007, RULE-025 |
| ↔ `authors` | tabla `BOOK_AUTHOR` | N:M con Author | — |
| ↔ `relatedBooks` | tabla `BOOK_RELATED_BOOK` | N:M consigo mismo | — |

### Category — tabla `CATEGORY`
Ubicación: `WEB-INF/classes/com/webratio/webapp/Category.hbm.xml:5-57`, `WEB-INF/descr/sql/structure.sql:166-167`.

| Campo | Tipo legacy | Notas | Reglas |
|---|---|---|---|
| `oid` | integer, PK | | |
| `category` (nombre) | varchar(255) | obligatorio en el formulario; sin UNIQUE | RULE-015 |
| → `parent` | FK `CATEGORY_OID` a la misma tabla | un solo padre; NULL = raíz; se permiten ciclos | RULE-016, RULE-024, RULE-025 |
| `# books` | integer, **derivado** | `CATEGORY_BOOKS_VIEW`: libros directos, sin subcategorías | RULE-007, RULE-025 |
| `has parent` | integer, **derivado** | `CATEGORY_HAS_PARENT_VIEW`: 0 raíz, 1 subcategoría; no se usa | RULE-007 |
| ↔ `relatedCategories` | tabla `CATEGORY_RELATED_CATEGORY` | N:M consigo mismo; excluye la propia | RULE-016 |

Semilla: 14 categorías, 4 raíces (1, 2, 4, 7) sin libros y 10 subcategorías con 6 libros cada una.

### Author — tabla `AUTHOR`
Ubicación: `WEB-INF/classes/com/webratio/webapp/Author.hbm.xml:5-9`.

| Campo | Tipo legacy | Notas | Reglas |
|---|---|---|---|
| `oid` | integer, PK | | |
| `name` | varchar(255) | autocompletado por prefijo en la administración (`page3`, `page6`) | — |

### EditorialReview — tabla `EDITORIAL_REVIEW`
Ubicación: `WEB-INF/classes/com/webratio/webapp/EditorialReview.hbm.xml:5-20`.

| Campo | Tipo legacy | Notas | Reglas |
|---|---|---|---|
| `oid` | integer, PK | | |
| `reviewer` | varchar | no obligatorio | RULE-018 |
| `review` | clob | no obligatorio | RULE-018 |
| `addedOn` | timestamp | se reescribe en cada edición | RULE-023 |
| → `book` | FK `BOOK_OID` | el alta desde la administración no lo rellena | RULE-023, RULE-008 |

### Comment — tabla `COMMENT`
Ubicación: `WEB-INF/classes/com/webratio/webapp/Comment.hbm.xml:5-19`.

| Campo | Tipo legacy | Notas | Reglas |
|---|---|---|---|
| `oid` | integer, PK | | |
| `comment` | clob(10000) | obligatorio | RULE-012 |
| `addedOn` | timestamp | hora del servidor | RULE-012 |
| → `book` | FK `BOOK_OID` | fijado por el servidor | RULE-012, RULE-008 |
| (autor) | — | **no existe**: no hay relación con el usuario | RULE-012 |

## Carrito (base H2 en memoria `session_vdb`, `duration="volatileSession"`)

### Cart — tabla `CART`
Ubicación: `WEB-INF/classes/datamodel.xml:82-89`, `WEB-INF/classes/com/webratio/webapp/cart/Cart.hbm.xml:8-33`.

| Campo | Tipo legacy | Notas | Reglas |
|---|---|---|---|
| `oid` | integer, PK | uno por sesión, sin restricción de unicidad; `IncrementGenerator` común a todas las sesiones | RULE-019 |
| `date` | timestamp | instante de creación | RULE-019 |
| `WROWNERID` | integer | propietario = la sesión (no el usuario); el filtro Hibernate `ownerFilter` (`Cart.hbm.xml:5-7,23`) lo aplica a todas las consultas y aísla los carritos de sesiones distintas | RULE-019, RULE-022 |
| `totalAmount` | double, **derivado** | `CART_TOTAL_AMOUNT_VIEW`: suma de líneas; NULL si no hay líneas | RULE-005 |
| (usuario) | — | **no existe**: el carrito no pertenece al usuario | RULE-022 |

### CartItem — tabla `CART_ITEM`
Ubicación: `WEB-INF/classes/com/webratio/webapp/cart/CartItem.hbm.xml:8-34`.

| Campo | Tipo legacy | Notas | Reglas |
|---|---|---|---|
| `oid` | integer, PK | orden de alta = orden por defecto | RULE-031 |
| `quantity` | integer | obligatorio en el formulario, sin mínimo ni máximo; NULL admitido en el esquema | RULE-009, RULE-021 |
| `unitaryAmount` | double | copia del precio de venta al añadir (no se recalcula) | RULE-020, RULE-004 |
| `product` | varchar | OID del libro como texto (no es FK) | RULE-020 |
| `title`, `coverThumbnail` | varchar | copiados del libro al añadir | RULE-020 |
| `WROWNERID` | integer | igual que en Cart (`CartItem.hbm.xml:5-7,24`) | RULE-022 |
| `partialAmount` | double, **derivado** | `CART_ITEM_PARTIAL_AMOUNT_VIEW`: cantidad × importe unitario | RULE-004 |
| → `cart` | FK `CART_OID` | | RULE-019 |

## Observaciones para el destino

- Todos los importes son `double`; el destino usa `BigDecimal` / `numeric` con escala y redondeo explícitos
  (`CLAUDE.md`). Las preguntas abiertas están en RULE-001 y RULE-026.
- `CartItem.product` no es una clave foránea al libro; en PostgreSQL convendrá que lo sea.
- La migración de la semilla debe normalizar los ISBN con espacio final (RULE-013) y decidir qué hacer con
  `rating` NULL.
