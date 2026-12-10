---
description: "Tareas de 001 · Catálogo: navegación, categorías y búsqueda"
---

# Tasks: Catálogo · navegación, categorías y búsqueda

**Input**: documentos de diseño de `specs/001-catalogo-navegacion/`: [plan.md](plan.md),
[spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md),
[contracts/catalogo.openapi.yaml](contracts/catalogo.openapi.yaml) y [quickstart.md](quickstart.md).

**Tests**: obligatorias por la constitución (III y VI). La prueba de cada regla va **antes** de la
implementación que la satisface y lleva su `RULE-xxx` en el nombre visible
(`@DisplayName("RULE-016 …")` / `test('RULE-028 …')`). Las P0 de 001 son RULE-016 (T011), RULE-017
(T023) y RULE-025 (descartada, T048).

**Responsables** (reparto de `plan.md`):

- `aggg15`: backend, migración, scripts de datos e imágenes, y documentación de 001.
- `abcb5-ua`: frontend, compose y recorridos Playwright.

Cada tarea indica su responsable entre paréntesis. Las tareas ya integradas en la rama de 001 están
marcadas con la PR que las cerró.

**Organization**: por historia de usuario. US1 (P1): recorrer por categorías · US2 (P2): destacados ·
US3 (P2): relacionadas · US4 (P2): búsqueda.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- **[Story]**: historia a la que pertenece (US1–US4).
- Rutas: `backend/src/main/java/bookstore/…`, `backend/src/test/java/bookstore/…`,
  `backend/src/main/resources/…` y `frontend/src/…`.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: proyectos de backend y frontend que compilan y pasan el CI.

- [x] T001 (aggg15) Crear el proyecto Maven del backend en `backend/pom.xml`.
  - Padre `spring-boot-starter-parent` **4.2.0** y `java.version` 25.
  - Dependencias: `spring-boot-starter-webmvc`, `-data-jpa`, `-security`, `-validation`, `-actuator`,
    `flyway-core` + `flyway-database-postgresql` (versión gestionada, 12.11.0), `postgresql`
    (42.7.14), `springdoc-openapi-starter-webmvc-ui` **3.2.1** y el BOM `spring-modulith-bom`
    **2.2.0** (`spring-modulith-starter-core`).
  - Pruebas: `spring-boot-starter-test`, `spring-boot-testcontainers`,
    `testcontainers-postgresql` (2.0.5) y `spring-modulith-starter-test`.
  - Sin rangos de versión (R1, D12). Añadir el *wrapper* `backend/mvnw` y `backend/.mvn/`.
- [x] T002 (aggg15) Crear `backend/src/main/java/bookstore/BookstoreApplication.java` y
  `backend/src/main/resources/application.yaml`.
  - `spring.datasource.url/username/password` desde `SPRING_DATASOURCE_*` (sin valores por defecto
    con secretos).
  - `spring.jpa.hibernate.ddl-auto=validate` y `spring.jpa.open-in-view=false`.
  - `spring.mvc.problemdetails.enabled=true`.
  - `management.endpoints.web.exposure.include=health`.
  - springdoc en `/v3/api-docs`.
  - `server.port=8080`.
- [x] T003 [P] (aggg15) Crear `backend/Dockerfile` por etapas:
  - compilar con `eclipse-temurin:25.0.5_8-jdk-alpine` y `./mvnw -B -ntp package -DskipTests`;
  - ejecutar con `eclipse-temurin:25.0.5_8-jre-alpine` como usuario sin privilegios;
  - `HEALTHCHECK` con `wget -qO- http://127.0.0.1:8080/actuator/health`;
  - añadir `backend/.dockerignore`.

  Al terminar, avisar a `abcb5-ua` en #2 (tarea T039).
- [x] T004 [P] (aggg15) Añadir `backend/target/` y `backend/.mvn/wrapper/maven-wrapper.jar` (si no se
  versiona) a `.gitignore`, y comprobar que el job «Backend» del CI detecta Maven y ejecuta
  `./mvnw -B -ntp verify`.
- [x] T005 [P] (abcb5-ua) Frontend base: Next.js 16.5.1, maquetación accesible, cliente `src/lib/api.ts`
  con `problem+json` y CSRF por cookie, Playwright con axe en tres anchos y `frontend/Dockerfile`.
  **Hecha en #19.**

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: esquema y datos del catálogo, límites entre módulos, seguridad, errores y precio. Ninguna
historia puede empezar sin esta fase.

### Pruebas (antes de la implementación)

- [x] T006 [P] (aggg15) Prueba `backend/src/test/java/bookstore/ModulosTest.java`:
  `ApplicationModules.of(BookstoreApplication.class).verify()` (principio II, R2).
- [x] T007 [P] (aggg15) Configuración común de Testcontainers en
  `backend/src/test/java/bookstore/ContenedoresPrueba.java`: `@TestConfiguration` con
  `PostgreSQLContainer` de `postgres:18.7-alpine3.25` y `@ServiceConnection`.
- [x] T008 (aggg15) Prueba `backend/src/test/java/bookstore/catalogo/MigracionCatalogoIT.java`:
  - `@DisplayName("FR-012 la migración carga el catálogo del legacy")`: 60 libros, 14 categorías (4
    raíces), 23 relaciones entre categorías, 69 autores, 70 libro–autor, 88 comentarios y 60 reseñas;
  - `@DisplayName("RULE-013 la migración quita los espacios de ISBN, títulos y nombres")`: 0 filas con
    `isbn <> trim(isbn)`, ni en `titulo`, `autor.nombre` o `categoria.nombre`; todos los ISBN miden 10;
  - `@DisplayName("RULE-028 la marca de destacado se migra")`: destacados = {11, 15, 18, 22, 26, 30}.
- [x] T009 (aggg15) En `MigracionCatalogoIT`, `@DisplayName("D07 el esquema rechaza ISBN repetido,
  precio negativo y descuento fuera de 0–100")`: inserciones con un ISBN existente, con
  `precio_lista = -5` y con `descuento = 101` fallan con `DataIntegrityViolationException`. Es una
  comprobación de D07; la prueba P0 de RULE-014 es la de 002 (analyze D1).
- [x] T010 [P] (aggg15) Prueba `backend/src/test/java/bookstore/catalogo/precio/CalculadoraPreciosTest.java`
  con `@DisplayName("RULE-001 precio de venta con 2 decimales HALF_UP (D06)")`:
  - 30 / 11.1 → `26.67`;
  - 145 / 56.5 → `63.08` (63.075);
  - 70.35 / 21.6 → `55.15` (55.1544);
  - 29.88 / 15.6 → `25.22`;
  - descuento 0 → precio de lista.
- [x] T011 (aggg15) Prueba P0 `backend/src/test/java/bookstore/catalogo/JerarquiaCategoriasIT.java` con
  `@DisplayName("RULE-016 la base de datos impide un tercer nivel, una categoría padre de sí misma y
  los ciclos")`. Sobre los datos migrados, fallan:
  - `insert` de una hija de la subcategoría 9 (tercer nivel);
  - `update categoria set padre_id = id where id = 9`;
  - `update categoria set padre_id = 9 where id = 1` (el ciclo 1 → 9 → 1 del legacy, `docs/memoria.md`
    §2.3);
  - poner padre a una raíz que tiene hijas.

  Insertar una subcategoría nueva de la raíz 1 funciona.

### Implementación

- [x] T012 (aggg15) Escribir `backend/src/main/resources/db/migration/V1__catalogo_esquema.sql` según
  [data-model.md](data-model.md):
  - `categoria(id bigint PK generated by default as identity, nombre varchar(255) NOT NULL, padre_id
    bigint NULL FK categoria)` con `CHECK (padre_id IS NULL OR padre_id <> id)` y el disparador
    `categoria_dos_niveles` (`BEFORE INSERT OR UPDATE`: rechaza que el padre no sea raíz y que una
    categoría con hijas pase a tener padre);
  - `categoria_relacionada(categoria_id, relacionada_id)` con PK compuesta y
    `CHECK (categoria_id <> relacionada_id)`;
  - `libro`:
    - `isbn varchar(13) NOT NULL UNIQUE`;
    - `titulo varchar(255) NOT NULL`;
    - `descripcion text NULL`;
    - `precio_lista numeric(10,2) NOT NULL CHECK (precio_lista >= 0)`;
    - `descuento numeric(5,2) NOT NULL DEFAULT 0 CHECK (descuento BETWEEN 0 AND 100)`;
    - `idioma`, `paginas` y `publicado` `varchar(255) NULL`;
    - `portada varchar(255) NULL` y `miniatura varchar(255) NULL`;
    - `destacado boolean NOT NULL DEFAULT false`;
    - `categoria_id bigint NULL FK categoria`;
    - índices sobre `categoria_id` y `destacado`;
  - `autor(id, nombre varchar(255) NOT NULL)` y `libro_autor(libro_id, autor_id)` con PK compuesta;
  - `comentario(id, libro_id NOT NULL FK, texto text NOT NULL, creado_en timestamptz NOT NULL)`;
  - `resena_editorial(id, libro_id NOT NULL FK, revisor varchar(255) NULL, texto text NOT NULL,
    creada_en timestamptz NULL)`.
- [x] T013 (aggg15) Escribir `tools/generar-datos-catalogo.py`. Lee
  `legacy/BookStore/WEB-INF/descr/sql/data.sql`, sin escribir en `legacy/`, y genera
  `backend/src/main/resources/db/migration/V2__catalogo_datos.sql`:
  - `trim` de ISBN, títulos, nombres de autor y de categoría;
  - `HIGHLIGHTED` 0/1 → `false`/`true`;
  - `portada = '/imagenes/libros/{id}.jpg'` y `miniatura = '/imagenes/libros/{id}-mini.jpg'`;
  - fechas como `timestamp … AT TIME ZONE 'Europe/Madrid'`;
  - `CATEGORY_RELATED_CATEGORY (CATEGORY_OID, CATEGORY_OID_2)` → `(categoria_id, relacionada_id)`;
  - sin `AUTHORS_LIST`, `RATING`, `BOOK_RELATED_BOOK` ni usuarios, grupos o pedidos;
  - una cabecera SQL que enumera estas normalizaciones (R9).
- [x] T014 (aggg15) Generar y versionar `V2__catalogo_datos.sql` con T013, y escribir
  `V3__catalogo_secuencias.sql`, que reinicia cada identidad en `max(id) + 1`. Con esto pasan T008,
  T009 y T011.
- [x] T015 [P] (aggg15) Escribir `tools/copiar-portadas.sh`: copia las 60 portadas y las 60 miniaturas
  de `legacy/BookStore/upload/…` (las rutas de `COVER` y `COVER_THUMBNAIL`) a
  `frontend/public/imagenes/libros/{id}.jpg` y `{id}-mini.jpg`, sin escribir en `legacy/`. Ejecutarlo
  y versionar las 120 imágenes (unos 560 KB, R10).
- [x] T016 [P] (aggg15) Escribir `backend/src/main/java/bookstore/comun/errores/ManejadorErrores.java`
  (`@RestControllerAdvice`): respuestas `ProblemDetail` con `title` y `detail` en español y sin trazas:
  - 404 «Categoría no encontrada»;
  - 400 «Parámetros no válidos», con la propiedad `errores[{campo, mensaje}]`, para `pagina < 0`, un
    identificador no numérico y `q` de más de 100 caracteres;
  - 405 para métodos no admitidos;
  - 500 genérico sin detalles.

  Crear `backend/src/main/java/bookstore/comun/package-info.java` con
  `@ApplicationModule(type = Type.OPEN)`.
- [x] T017 [P] (aggg15) Escribir `backend/src/main/java/bookstore/comun/seguridad/ConfiguracionSeguridad.java`:
  - abre solo `GET /api/catalogo/**`, `GET /actuator/health`, `/v3/api-docs/**` y `/swagger-ui/**`;
  - deniega todo lo demás (`anyRequest().denyAll()`), con denegación por defecto (R7);
  - CSRF con `CookieCsrfTokenRepository.withHttpOnlyFalse()` y `CsrfTokenRequestAttributeHandler`
    (D08);
  - sin formulario de inicio de sesión ni `httpBasic` (la identidad llega con 004).
- [x] T018 (aggg15) Entidades JPA de solo lectura (`@Immutable`) y repositorios en
  `backend/src/main/java/bookstore/catalogo/categorias/` (`Categoria`, `CategoriaRepositorio`),
  `…/libros/` (`Libro`, `LibroRepositorio`) y `…/autores/` (`Autor`), según data-model.md.
- [x] T019 (aggg15) Escribir `backend/src/main/java/bookstore/catalogo/precio/CalculadoraPrecios.java`:
  - `precioVenta(precioLista, descuento) = precioLista − precioLista × descuento / 100`;
  - `BigDecimal`, con `ESCALA = 2` y `RoundingMode.HALF_UP` declarados como constantes públicas en
    esta clase (D06, R3);
  - pasa T010;
  - 002 la amplía con el ahorro.

**Checkpoint**: `./mvnw verify` en verde con T006–T011. Ya pueden empezar las historias.

---

## Phase 3: User Story 1 - Recorrer el catálogo por categorías desde la portada (Priority: P1) 🎯 MVP

**Goal**: árbol de categorías de dos niveles en la portada, página de cada categoría con sus libros
paginados (una raíz incluye los de sus subcategorías) y enlace a la ficha.

**Independent Test**: con los datos migrados, `GET /api/catalogo/categorias/9/libros` devuelve los 6
libros de «Art» por título. En la interfaz, portada → «Arts & Entertainment» → «Art» muestra esos 6
sin sesión.

### Tests for User Story 1

- [x] T020 [P] [US1] (aggg15) Prueba `backend/src/test/java/bookstore/catalogo/CategoriasApiIT.java`
  (MockMvc + Testcontainers):
  - `@DisplayName("RULE-031 árbol de categorías por nombre en cada nivel")`: 4 raíces en orden y la 1
    con Architecture, Art y Graphic Design (FR-001);
  - `@DisplayName("RULE-031 libros de «Art» por título")`: los 6 títulos exactos del escenario 2 de la
    US1, en ese orden (SC-003);
  - `@DisplayName("RULE-007 una raíz muestra los libros de sus subcategorías")`: la 1 → 18 (Cambio
    intencionado, FR-004);
  - `@DisplayName("FR-005 cada libro del listado lleva autores, precio y miniatura")`: el 22 →
    `autores[0].nombre = "Traci Bautista"`, `precioVenta = "25.22"`, `moneda = "EUR"` y
    `miniatura = "/imagenes/libros/22-mini.jpg"`;
  - 404 `application/problem+json` para la categoría 99 y 400 para `pagina=-1` y para un id `abc`;
  - con una raíz de prueba sin subcategorías ni libros, `totalElementos = 0` (caso límite; analyze
    G3).
- [x] T021 [P] [US1] (aggg15) En `CategoriasApiIT`, `@DisplayName("RULE-030 libros de una categoría en
  páginas de 20")`: con una subcategoría de prueba de 25 libros creada en la prueba (R13), la página 0
  tiene 20, la 1 tiene 5, `totalPaginas = 2`, y la página 5 devuelve `elementos` vacío.
- [x] T022 [P] [US1] (aggg15) Prueba `backend/src/test/java/bookstore/catalogo/ContratoOpenApiIT.java`:
  `/v3/api-docs` expone las 5 operaciones del contrato con sus `operationId` (`listarCategorias`,
  `obtenerCategoria`, `listarLibrosDeCategoria`, `listarDestacados` y `buscarLibros`).
- [x] T023 [P] [US1] (aggg15) Prueba P0 `backend/src/test/java/bookstore/catalogo/CatalogoSoloLecturaIT.java`
  con `@DisplayName("RULE-017 el catálogo es de solo lectura para cualquiera")`:
  - `POST`, `PUT`, `PATCH` y `DELETE` sobre `/api/catalogo/categorias`, `/api/catalogo/categorias/9`,
    `/api/catalogo/categorias/9/libros`, `/api/catalogo/destacados` y `/api/catalogo/libros`, con y
    sin token CSRF, responden 403 o 405, nunca 2xx;
  - después, los recuentos de `libro`, `categoria`, `categoria_relacionada` y `autor` no cambian.

### Implementation for User Story 1

- [x] T024 [P] [US1] (aggg15) DTO publicados (records) en `backend/src/main/java/bookstore/catalogo/api/`:
  - `Referencia(id, nombre)`;
  - `CategoriaRaiz(id, nombre, subcategorias)`;
  - `DetalleCategoria(id, nombre, padre, subcategorias, relacionadas)`;
  - `LibroResumen(id, titulo, autores, precioVenta, moneda, miniatura)`, con `precioVenta` serializado
    como cadena con 2 decimales;
  - `PaginaLibros(pagina, tamano, totalElementos, totalPaginas, elementos)`.

  Deben coincidir con los esquemas del contrato.
- [x] T025 [US1] (aggg15) `backend/src/main/java/bookstore/catalogo/categorias/CategoriaServicio.java`:
  - árbol: raíces y subcategorías por `nombre COLLATE "C"`;
  - detalle con padre y subcategorías; 404 si no existe;
  - libros de una categoría: los suyos y, si es raíz, los de sus subcategorías; orden
    `titulo COLLATE "C", id`; 20 por página;
  - autores de cada libro por nombre;
  - precio con `CalculadoraPrecios`.

  Pasan T020 y T021.
- [x] T026 [US1] (aggg15) `backend/src/main/java/bookstore/catalogo/CatalogoControlador.java`, con solo
  `@GetMapping` (`/api/catalogo/categorias`, `/{categoriaId}` y `/{categoriaId}/libros?pagina`) y los
  `operationId` del contrato. Validación de `pagina >= 0` con `@Min(0)`. Pasan T022 y T023.
- [x] T027 [US1] (abcb5-ua) Pantallas `/` (árbol) y `/categorias/[id]?pagina=N` (subcategorías,
  libros paginados, «Categoría no encontrada» con 404) contra el contrato, con datos simulados.
  **Hecha en #21.**
- [x] T028 [US1] (abcb5-ua) Recorrido Playwright `frontend/e2e/catalogo.spec.ts`: `RULE-031` portada →
  raíz → «Art» → enlace a la ficha, 404 de categoría y recorrido con teclado, con axe en 375, 768 y
  1280 px, sobre la simulación. **Hecho en #21**; se repite contra la pila en T040.

**Checkpoint**: la US1 funciona en el backend real. MVP de 001.

---

## Phase 4: User Story 2 - Ver los libros destacados en la portada (Priority: P2)

**Goal**: bloque de destacados en la portada, por título; no aparece si no hay ninguno.

**Independent Test**: `GET /api/catalogo/destacados` devuelve los 6 títulos del escenario 1 de la US2,
en orden.

### Tests for User Story 2

- [x] T029 [P] [US2] (aggg15) Prueba `backend/src/test/java/bookstore/catalogo/DestacadosApiIT.java`:
  - `@DisplayName("RULE-028 destacados por título")`: los 6 títulos exactos («Agile Web Development
    with Rails : A Pragmatic Guide» … «The Adsense Code: …»), en ese orden, cada uno con su precio y
    su miniatura;
  - `@DisplayName("RULE-028 sin destacados la lista está vacía")`: tras `update libro set destacado =
    false` en una transacción de prueba, se obtiene `[]`.

### Implementation for User Story 2

- [x] T030 [US2] (aggg15) Añadir `GET /api/catalogo/destacados` (`listarDestacados`) a
  `CatalogoControlador` y a `backend/src/main/java/bookstore/catalogo/libros/LibroServicio.java`:
  `destacado = true`, por `titulo COLLATE "C", id`, sin paginar. Pasa T029.
- [x] T031 [US2] (abcb5-ua) Bloque «Libros destacados» en `frontend/src/app/page.tsx`, que no se
  muestra si la lista está vacía, y su prueba `RULE-028` en Playwright. **Hecho en #21.**

---

## Phase 5: User Story 3 - Descubrir categorías relacionadas (Priority: P2)

**Goal**: la página de una categoría muestra sus relacionadas (relación dirigida, por nombre); sin
relacionadas no hay bloque.

**Independent Test**: `GET /api/catalogo/categorias/9` → `relacionadas` = Architecture, Graphic Design
e History.

### Tests for User Story 3

- [x] T032 [P] [US3] (aggg15) Prueba `backend/src/test/java/bookstore/catalogo/RelacionadasApiIT.java`
  con `@DisplayName("FR-006 categorías relacionadas, dirigidas y por nombre")` (comportamiento de
  `hinu3`, sin RULE):
  - la 9 → Architecture, Graphic Design e History;
  - la 4 → Literature & Fiction, Mystery & Thrillers y Romance;
  - la 1 → `[]`.

### Implementation for User Story 3

- [x] T033 [US3] (aggg15) En `CategoriaServicio.detalle`, cargar `relacionadas` desde
  `categoria_relacionada` (`categoria_id` = la categoría pedida), por `nombre COLLATE "C"`. Pasa T032.
- [x] T034 [US3] (abcb5-ua) Bloque «Categorías relacionadas» en
  `frontend/src/app/categorias/[id]/page.tsx`, solo si hay. **Hecho en #21.**

---

## Phase 6: User Story 4 - Buscar libros desde el catálogo público (Priority: P2)

**Goal**: búsqueda pública con un solo texto en título, ISBN y autores asociados, con `%` y `_`
literales, por título y 10 por página.

**Independent Test**: `GET /api/catalogo/libros?q=caravaggio` → «The Lost Painting: The Quest for a
Caravaggio Masterpiece».

### Tests for User Story 4

- [x] T035 [P] [US4] (aggg15) Prueba `backend/src/test/java/bookstore/catalogo/BusquedaApiIT.java`:
  - `@DisplayName("RULE-027 busca en el título sin distinguir mayúsculas")`: `CARAVAGGIO` → 1 libro;
  - `@DisplayName("RULE-027 busca en el ISBN")`: `0471` → «Architectural Graphic Standards for
    Residential Construction»;
  - `@DisplayName("RULE-027 busca en los autores asociados")`: `mcmorrough` → libro 1 con
    `precioVenta = "26.67"` (Cambio intencionado, FR-008);
  - `@DisplayName("RULE-027 % y _ son literales")`: `%` → 0 y `_` → 0 (FR-009, SEC-020);
  - `@DisplayName("RULE-030 búsqueda vacía: 60 libros en 6 páginas de 10")`, con espacios
    alrededor de `q` ignorados;
  - `@DisplayName("RULE-031 resultados por título")` (Cambio intencionado, FR-010): orden de la
    página 0 de la búsqueda vacía;
  - `q` de 101 caracteres → 400 `problem+json` con `errores[0].campo = "q"`;
  - sin resultados → `totalElementos = 0` (FR-011);
  - con un libro de prueba con `categoria_id = NULL` y destacado, aparece en la búsqueda y en
    destacados, pero en ningún listado por categoría (caso límite; analyze G2).

### Implementation for User Story 4

- [x] T036 [US4] (aggg15) `backend/src/main/java/bookstore/catalogo/libros/BusquedaServicio.java`:
  - `trim` de `q`; vacío → todos;
  - escapar `\`, `%` y `_`; patrón `%texto%`;
  - `lower(titulo) like lower(:p) escape '\' or lower(isbn) like … or exists (select 1 from libro_autor
    la join autor a … where lower(a.nombre) like …)`;
  - orden `titulo COLLATE "C", id`; 10 por página (R4).
- [x] T037 [US4] (aggg15) Añadir `GET /api/catalogo/libros?q&pagina` (`buscarLibros`) a
  `CatalogoControlador`, con `@Size(max = 100)` sobre `q`. Pasa T035.
- [x] T038 [US4] (abcb5-ua) Pantalla `/buscar?q=…&pagina=N` con `maxlength=100`, recorte de espacios,
  mensaje sin resultados y página más allá de la última sin error, y sus pruebas `RULE-027` y
  `RULE-030` en Playwright. **Hecha en #21.**

**Checkpoint**: las cuatro historias funcionan en el backend real.

---

## Phase 7: Polish & Cross-Cutting Concerns

### Integración (abcb5-ua)

- [x] T039 (abcb5-ua) Crear `compose.yaml`, `.env.example` y el proxy (`nginx` con versión fijada y sin
  root: `/api` → `backend:8080`, `/` → `frontend:3000`). PostgreSQL `postgres:18.7-alpine3.25` con
  volumen y comprobaciones de salud. Añadir al CI el paso que arranca la pila (R12, D11). Depende de
  T003.
- [x] T040 (abcb5-ua) Ejecutar los recorridos Playwright contra la pila real (`E2E_BASE_URL`) en el CI.
  Comparar con el legacy los destacados y los libros de «Art» (SC-003) y guardar la salida en
  `docs/evidencias/001-playwright-pila.txt`.
  - Añadir un recorrido con la API interceptada (`page.route`) que devuelva 500: se ve
    `MensajeError` con «Reintentar» (FR-017, caso «Fallo del servicio»; analyze G1).
  - Conservar siempre las capturas de los tres anchos como artefacto del CI (constitución VI;
    analyze U1).
  - Hecho (#22): el CI ejecuta los recorridos contra el doble y después contra la pila de
    `compose.yaml`. Evidencia real en `docs/evidencias/001-playwright-pila.txt`: 33 pasan y 6
    omitidas (T043 `fixme` y el fallo del servicio, que solo se provoca con el doble, porque las
    llamadas a la API salen del servidor y `page.route` no las intercepta). SC-003 coincide con el
    legacy (`docs/evidencias/001-comparar-legacy.py`).
- [x] T041 (abcb5-ua) **Condición para integrar #20 (analyze C1).** Cuando T040 esté en verde, sacar la simulación (`src/simulacion/`,
  `CATALOGO_SIMULADO`) del código que va en la imagen, o eliminarla. La interfaz no repite reglas de
  negocio (constitución II; revisión de #21, comentario 1).
  - Hecho antes de T040 (#22): la interfaz siempre llama a la API; las pruebas usan un doble HTTP en
    `frontend/e2e/doble-api/`, excluido de la imagen por `.dockerignore`.
- [x] T042 [P] (abcb5-ua) Ruta ligera de salud del frontend que no dependa de la API (por ejemplo
  `/salud`), usada en el `HEALTHCHECK` y en `compose.yaml` (revisión de #19).
- [x] T043 [P] (abcb5-ua) Que el texto de «Categoría no encontrada» llegue en el HTML inicial, no solo
  en el payload RSC (revisión de #21, comentario 2).
  - **Decisión (aggg15 y abcb5-ua, revisión de #22): se deja así.** El estado 404 es correcto y el
    mensaje se ve con JavaScript; no se añade un `proxy.ts`. Motivo: en Next 16.5.1 cualquier `notFound()` en una página dinámica envía el 404 con un HTML
    de error vacío y el texto solo en el payload RSC (comprobado con una ruta mínima); solo las
    rutas inexistentes traen el texto en el HTML. Prueba en `e2e/catalogo.spec.ts` con `test.fixme`.

### Validación y documentación (aggg15)

- [x] T044 (aggg15) **Hecho contra la pila de compose (2026-12-10, `docs/evidencias/001-quickstart.txt`).** Ejecutar [quickstart.md](quickstart.md) contra la pila (secciones 3 y 5) y guardar la
  salida real en `docs/evidencias/001-quickstart.txt`. Medir que la búsqueda y los listados responden
  en menos de 1 s (SC-005).
- [x] T045 (aggg15) Rellenar las filas de 001 en `docs/trazabilidad.md` con el nombre real de cada
  prueba y su estado:
  - RULE-016 (Cambio intencionado, T011);
  - RULE-017 (Conservada sin administración, T023);
  - RULE-025 (Descartada, fuera de alcance);
  - RULE-001 (T010, T020);
  - RULE-007 (Cambio intencionado, T020);
  - RULE-013 (T008);
  - RULE-027 (Cambio intencionado, T035);
  - RULE-028 (T029);
  - RULE-030 (T021, T035);
  - RULE-031 (T020, T035);
  - FR-006 sin RULE (T032).
- [x] T046 (aggg15) Escribir en `docs/memoria.md` los apartados de 001:
  - Diseño: decisiones D06–D12, modelo y API;
  - Implementación: ciclo Spec Kit con los commits citados;
  - Pruebas: cobertura de las P0 y comparación con el legacy.
- [x] T047 (aggg15) Pasar `/speckit-analyze` y guardar el informe en
  `specs/001-catalogo-navegacion/analysis/`. Sin hallazgos CRITICAL abiertos.
- [x] T048 (aggg15) Dejar constancia de RULE-025 como **Descartada (fuera de alcance:
  Administración)** en `docs/trazabilidad.md` y `docs/memoria.md` §2.3, con sus defectos comprobados
  para una futura especificación de Administración (FR-016).
- [x] T049 (abcb5-ua) Revisar y aprobar la PR #20. Integrarla en `main` y poner la etiqueta
  `001-implementada` (`docs/agrupamiento.md`, D09).

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (1)**: sin dependencias. T005 ya está hecha.
- **Foundational (2)**: depende de T001–T002. Bloquea todas las historias.
  - Dentro de la fase, T006–T011 (pruebas) van antes de T012–T019.
  - T013 → T014.
  - T010 → T019.
- **US1 (3)**: depende de la fase 2. T020–T023 → T024–T026.
- **US2 (4), US3 (5) y US4 (6)**: dependen de la fase 2 y de T024 (DTO). Pueden ir en paralelo entre
  sí y con el final de la US1. Las tres añaden métodos a `CatalogoControlador`, así que conviene
  hacerlo en commits distintos.
- **Pulido (7)**:
  - T039 depende de T003;
  - T040 depende de T039 y de las historias;
  - T041 depende de T040;
  - T044 depende de T039;
  - T047 va antes de la integración (T049).

### Parallel Opportunities

- Fase 1: T003 y T004 en paralelo tras T001.
- Fase 2: T006, T007 y T010 en paralelo. Tras T014, T015, T016 y T017 en paralelo.
- `aggg15` (backend) y `abcb5-ua` (T039, T042, T043) trabajan a la vez: lo único que comparten es el
  contrato, ya fijado.

### Parallel Example: User Story 1

```bash
# Pruebas de la US1 a la vez (ficheros distintos):
T020 CategoriasApiIT · T022 ContratoOpenApiIT · T023 CatalogoSoloLecturaIT
# Después, DTO e implementación:
T024 (DTO) → T025 (servicio) → T026 (controlador)
```

---

## Implementation Strategy

### MVP (US1)

1. Fase 1 (T001–T004) y fase 2 (T006–T019). Las pruebas fallan primero y pasan al terminar la
   implementación de la fase.
2. US1 (T020–T026). Validar con el escenario independiente y con la pantalla ya hecha (#21) apuntando
   a la API.
3. Avisar a `abcb5-ua` en cuanto exista T003 para que empiece T039.

### Incremental Delivery

US2 → US3 → US4. Son pequeñas: un método de servicio y uno de controlador cada una, con su prueba
antes. Después vienen la integración con compose (T039–T043), la validación (T044) y la documentación
(T045–T048).

### Commits

Pequeños y citando la tarea, por ejemplo `feat(001): árbol de categorías (T025)`. Sin líneas de
atribución a herramientas de IA. Cada tarea terminada se marca `[x]` en este fichero.
