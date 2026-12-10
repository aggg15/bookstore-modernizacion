# Investigación (fase 0): Catálogo · navegación, categorías y búsqueda

Fecha: 2026-12-10. Cada decisión tiene el formato **Decisión / Motivo / Alternativas**. Los datos del
legacy se han comprobado sobre `legacy/BookStore/WEB-INF/descr/sql/data.sql` y `structure.sql` con la
copia verificada por `tools/preparar-legacy.sh`.

## R1 · Versiones exactas (P07)

- **Decisión:**

  | Pieza | Versión | Origen |
  |---|---|---|
  | JDK | Eclipse Temurin **25.0.5+8** (imagen `eclipse-temurin:25.0.5_8-jre-alpine` en ejecución, `25.0.5_8-jdk-alpine` para compilar) | Docker Hub, 2026-12-10 |
  | Spring Boot | **4.2.0** (`spring-boot-starter-parent`) | Maven Central |
  | Dependencias que gestiona Boot 4.2.0 | Spring Framework 7.1.0 · Spring Security 7.2.0 · Hibernate 7.4.15.Final · Flyway 12.11.0 · Testcontainers 2.0.5 · controlador PostgreSQL 42.7.14 · Jackson 3.1.8 | `spring-boot-dependencies-4.2.0.pom` |
  | Spring Modulith | **2.2.0** (BOM) | Maven Central |
  | springdoc-openapi | **3.2.1** (`springdoc-openapi-starter-webmvc-ui`) | Maven Central |
  | PostgreSQL | **18.7** (imagen `postgres:18.7-alpine3.25`, también en Testcontainers) | Docker Hub |
  | Construcción | Maven con *wrapper* (`backend/mvnw`) | el CI ya detecta Maven |
  | Frontend | Next.js 16.5.1 · React 19.3.1 · Tailwind CSS 4.3.3 · Node.js 24.21.0 (`node:24.21.0-alpine`) | fijadas por `abcb5-ua` en #19 |

- **Estrategia de actualización:** las versiones de Java se fijan en el `pom.xml` (sin rangos) y las de
  Node en `package-lock.json`. Se actualiza solo a parches de la misma línea, en una PR propia con el
  CI en verde. Un cambio de línea (por ejemplo, Spring Boot 4.3) enmienda la tabla de la constitución.
- **Motivo:** son las versiones con soporte más recientes de las líneas que fija la constitución. Se
  usan las versiones que gestiona Spring Boot (Flyway, Testcontainers…) para no mezclar líneas.
- **Alternativas:** fijar Flyway 13.x por encima de lo que gestiona Boot. Se descarta porque obliga a
  sobrescribir la gestión de dependencias sin necesidad.

## R2 · Módulos y paquete base (principio II)

- **Decisión:** paquete base `bookstore`, con la clase de arranque `bookstore.BookstoreApplication`.
  - `bookstore.catalogo`: el módulo de 001 y 002. Publica solo servicios y DTO del subpaquete `api`.
  - `bookstore.comun`: piezas transversales (errores `problem+json`, seguridad, configuración). Se
    declara módulo compartido.
  - `bookstore.carrito` (003 y 004) e `bookstore.identidad` (pieza mínima de 004) los crean sus
    especificaciones.
- **Comprobación de límites:** **Spring Modulith** (`ApplicationModules.of(BookstoreApplication.class).verify()`)
  en una prueba JUnit que se ejecuta en CI.
- **Motivo:** Spring Modulith entiende los módulos como paquetes de primer nivel, que es justo lo
  que pide la constitución, y además documenta los módulos. Con ArchUnit habría que escribir las
  reglas a mano.
- **Alternativas:** ArchUnit 1.5.1. Se descarta por ser más trabajo para el mismo resultado.

## R3 · Precio de venta en los listados (FR-005, RULE-001, D06)

- **Decisión:** 001 crea `bookstore.catalogo.precio.CalculadoraPrecios`, que calcula el precio de
  venta: `precioLista − precioLista × descuento / 100`, con `BigDecimal` y redondeado a 2 decimales
  HALF_UP (D06). 002 la amplía con el ahorro (RULE-002) en lugar de crear otra.
- **Motivo:** la constitución (IV) exige declarar la escala y el redondeo en un solo sitio, y los
  listados de 001 ya muestran el precio.
- **Alternativas:** calcularlo en SQL. Se descarta porque repetiría la regla fuera del servicio.
- **Coordinación:** el plan de 002 (#18) coloca esta clase en `catalogo/ficha`. Hay que moverla a
  `catalogo/precio` y avisarlo en #18.

## R4 · Búsqueda (FR-007 a FR-010, RULE-027)

- **Decisión:**
  - Un único texto `q`. Se quitan los espacios al principio y al final, y se rechaza con 400 si pasa
    de 100 caracteres.
  - Coincide si el título, el ISBN o el nombre de algún autor asociado contiene el texto, sin
    distinguir mayúsculas (`lower(…) like lower(:patron) escape '\'`). Los autores se buscan con una
    subconsulta `exists` sobre `libro_autor`.
  - Antes de construir el patrón se escapan `\`, `%` y `_` (FR-009, SEC-020).
  - Si `q` queda vacío, se devuelven los 60 libros paginados.
  - Las páginas son de 10 y se ordena por título y luego por `id`.
- **Motivo:** reproduce RULE-027 en la coincidencia y aplica los cambios intencionados de la spec.
  Con 60 libros no hace falta un índice de texto.
- **Alternativas:** índice trigram (`pg_trgm`) o búsqueda de texto completo. Se descartan: no
  conservan la semántica «contiene» y el volumen no lo pide.

## R5 · Orden alfabético idéntico al legacy (SC-003, RULE-031)

- **Decisión:** todos los listados ordenan con `COLLATE "C"` (por código de carácter), con el `id`
  para desempatar.
- **Motivo:** Derby ordena por código Unicode. La colación por defecto de la imagen de PostgreSQL
  depende de la configuración regional y puede ignorar espacios y signos. Con `"C"` el orden es el
  mismo en cualquier máquina y coincide con el del legacy (lo comprueban las pruebas con las listas
  de «Art» y de destacados).
- **Alternativas:** colación lingüística ICU (`es-x-icu`). Se descarta porque no garantiza SC-003.

## R6 · Jerarquía de dos niveles y sin ciclos (FR-014, RULE-016)

- **Decisión:** la base de datos lo garantiza en V1:
  - `CHECK (padre_id <> id)`;
  - un disparador `BEFORE INSERT OR UPDATE` sobre `categoria` rechaza que el padre tenga a su vez
    padre y que una categoría con subcategorías pase a tener padre.
  - Con dos niveles, los ciclos son imposibles.
- **Prueba:** «RULE-016 …» con Testcontainers intenta un tercer nivel, una categoría que es su propio
  padre y el ciclo 1 → 9 → 1 del legacy, y comprueba que los tres fallan.
- **Motivo:** el catálogo es de solo lectura y no hay formulario. La única forma de meter datos
  inválidos es una migración, y la base de datos es quien puede impedirlo.
- **Alternativas:** validar en un servicio de alta. Se descarta porque no hay alta (fuera de
  alcance).

## R7 · Catálogo de solo lectura (FR-015, RULE-017) y seguridad (principio V)

- **Decisión:**
  - Spring Security deniega por defecto. 001 abre solo `GET /api/catalogo/**`,
    `GET /actuator/health` y la documentación OpenAPI.
  - Ningún controlador de 001 expone métodos de escritura.
  - CSRF con `CookieCsrfTokenRepository.withHttpOnlyFalse()` (cookie `XSRF-TOKEN`, cabecera
    `X-XSRF-TOKEN`) y `CsrfTokenRequestAttributeHandler`, como espera el cliente de #19 (D08).
- **Prueba:** «RULE-017 …» lanza `POST`, `PUT`, `PATCH` y `DELETE` contra las rutas del catálogo, con
  y sin token CSRF. Comprueba que se rechazan (403 o 405) y que los recuentos de la base de datos no
  cambian.
- **Motivo:** la administración no se implementa, así que nadie puede modificar el catálogo.
  Denegar por defecto evita que una ruta nueva quede abierta sin querer.
- **Alternativas:** abrir todo `/api/catalogo/**`. Se descarta porque 002 añade escrituras con sesión.

## R8 · Errores (FR-017, D08)

- **Decisión:**
  - Los errores salen como `application/problem+json` (`ProblemDetail` de Spring), con `title` y
    `detail` en español, sin trazas y con la lista `errores` (`campo`, `mensaje`) del contrato de 002 cuando hay
    parámetros no válidos.
  - 404 si la categoría no existe; 400 si `pagina` es negativa, si un identificador no es numérico o
    si `q` es demasiado largo.
- **Motivo:** es el formato que ya usa el cliente `src/lib/api.ts` de #19 y el contrato de 002.

## R9 · Migración del catálogo (FR-012, FR-013, D07)

- **Decisión:**
  - `V1__catalogo_esquema.sql`: tablas, restricciones de RULE-014 (ISBN único, precio ≥ 0,
    descuento 0–100) y el disparador de R6.
  - `V2__catalogo_datos.sql`: los datos del legacy, generados **una sola vez** por
    `tools/generar-datos-catalogo.py`. El script lee `data.sql` sin modificar `legacy/` y el SQL
    resultante se versiona.
  - `V3__catalogo_secuencias.sql`: ajusta las identidades al máximo `id` migrado.
  - Las normalizaciones se documentan en la cabecera de V2:
    - `trim` de ISBN, títulos, nombres de autor y de categoría (FR-013);
    - `HIGHLIGHTED` 0/1 → `false`/`true`;
    - rutas de imagen → `/imagenes/libros/{id}.jpg` y `/imagenes/libros/{id}-mini.jpg`.
- **Qué se migra:** 60 libros, 14 categorías, 23 relaciones entre categorías, 69 autores, 70 relaciones
  libro–autor, 88 comentarios y 60 reseñas editoriales. Las dos últimas tablas son las que necesita
  002 (D07).
- **Qué no se migra, y por qué:**
  - `AUTHORS_LIST`: siempre vacía; se sustituye por los autores asociados (FR-008).
  - `RATING` de `BOOK`: vacía; 002 crea sus valoraciones.
  - `BOOK_RELATED_BOOK` (110 filas): no está en el alcance de 001 ni de 002. Si se necesita, se
    añade con una migración posterior.
  - Usuarios, grupos y pedidos: fuera de alcance (SEC-002).
- **Fechas** de comentarios y reseñas: el legacy guarda `timestamp` sin zona; se cargan como hora de
  `Europe/Madrid`. 002 puede cambiarlo antes de que V2 se integre.
- **Motivo:** el SQL versionado se revisa en la PR y se ejecuta igual en Testcontainers y en compose.
  El script deja constancia de cómo se generó.
- **Alternativas:** cargar `data.sql` en tiempo de ejecución. Se descarta porque el legacy no se
  versiona ni se entrega.

## R10 · Imágenes de portada (FR-005)

- **Decisión:** `tools/copiar-portadas.sh` copia las 120 imágenes del legacy (60 portadas y 60
  miniaturas, unos 560 KB) a `frontend/public/imagenes/libros/`, con el nombre que fija R9. Lee
  `legacy/` sin escribir en él, y las imágenes se versionan. Las sirve el frontend como estáticos.
- **Motivo:** el contrato de 002 ya usa `/imagenes/libros/1.jpg`. Son pocas y pequeñas, y caben de
  sobra en el límite de 100 MB de la entrega.
- **Alternativas:** servirlas desde el backend o desde un volumen. Se descarta porque complica el
  despliegue sin ventaja.

## R11 · Páginas con dirección propia e indexables (FR-019, P01)

- **Decisión:** Next.js (App Router) con componentes de servidor que llaman a la API por `API_URL`.
  Las rutas son:
  - `/`: portada;
  - `/categorias/[id]?pagina=N`: categoría;
  - `/buscar?q=…&pagina=N`: búsqueda.

  En la dirección, la página empieza en 1; en la API, en 0.
- **Motivo (P01):** el enunciado fija Next.js. Además, el HTML se genera en el servidor, así que las
  páginas se pueden indexar y compartir sin depender de JavaScript en el cliente.
- **Alternativas:** React con Vite (solo cliente). Se descarta por P01 y por el enunciado.

## R12 · Entorno de despliegue (P06)

- **Decisión:**
  - Para la práctica, el entorno es Docker Compose en una sola máquina, con PostgreSQL en un volumen.
  - El backend expone `GET /actuator/health` para las comprobaciones de salud de compose.
  - Su imagen se construye por etapas: compila con el JDK y se ejecuta con el JRE como usuario sin
    privilegios.
  - No hay copias de seguridad ni objetivos de recuperación: los datos se regeneran con Flyway.
- **Motivo:** el enunciado pide arrancar con `docker compose up -d --build` en una máquina limpia, sin
  producción real.
- **Reparto:** `compose.yaml`, `.env.example` y el proxy son de `abcb5-ua` (#17). El `Dockerfile` del
  backend es de `aggg15`.

## R13 · Paginación de categorías con más de 20 libros (escenario 4 de la historia 1)

- **Decisión:** la prueba de paginación crea, con Testcontainers, una subcategoría de prueba con 25
  libros.
- **Motivo:** en los datos iniciales cada subcategoría tiene 6 libros y cada raíz 12 o 18, así que
  ninguna supera las 20 y el escenario no se puede comprobar con ellos.
