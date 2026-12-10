# Investigación (fase 0): Carrito · artículos e importes

La especificación ([spec.md](spec.md)) está aclarada (etiqueta `003-clarify`), así que no queda ningún
«NEEDS CLARIFICATION» técnico. Cada apartado sigue el formato Decisión / Motivo / Alternativas.

003 se construye sobre lo que deja 001 (rama `001-catalogo-navegacion`, PR #20): el backend Spring Boot
4.2 en el paquete `bookstore`, la seguridad con denegación por defecto y CSRF por cookie (D08), los
errores `problem+json`, `CalculadoraPrecios` (D06), el frontend Next.js y `compose.yaml`. No añade
ninguna dependencia nueva: las versiones son las de D12 (research R1 de 001).

## R1 · Punto de partida y dependencias de rama

- **Decisión:** la rama `003-carrito-articulos` sale de `main`. Antes de implementar, integra `main`
  con 001 ya dentro (#20). Si #20 tarda, se integra la rama de 001 directamente y se anota en la PR.
- **Motivo:** la especificación y el plan no necesitan código. La implementación sí necesita el
  backend y el frontend de 001.
- **Alternativas:** sacar la rama de `001-catalogo-navegacion`. Se descarta porque mezclaría las dos
  PR mientras 001 sigue en revisión.

## R2 · Módulo `carrito` y lo que usa de `catalogo`

- **Decisión:** nuevo módulo `bookstore.carrito`, hermano de `catalogo`.
  - Para añadir un libro necesita el título, la miniatura y el precio de venta del momento.
  - Los obtiene de una consulta publicada por el catálogo,
    `bookstore.catalogo.api.CatalogoConsultas#libroParaCarrito(long id)`, que devuelve
    `Optional<LibroParaCarrito(id, titulo, miniatura, precioVenta)>`.
  - La implementa `catalogo` con `CalculadoraPrecios` (RULE-001, D06).
  - `carrito` usa además la escala y el redondeo de `CalculadoraPrecios` (`catalogo :: precio`, D06),
    que también es interfaz publicada.
  - `carrito` no accede a entidades ni a repositorios del catálogo; `ModulosTest` (Spring Modulith) lo
    comprueba.
- **Motivo:** principio II, que exige límites explícitos entre módulos. El precio se calcula en un solo
  sitio. `api` ya es una interfaz con nombre del catálogo, publicada en 001.
- **Alternativas:**
  - Leer la tabla `libro` desde `carrito`: rompe el límite entre módulos.
  - Que el navegador envíe el precio: lo prohíbe la constitución IV.

## R3 · A quién pertenece el carrito (FR-013, clarify Q1 y frontera con 004)

- **Decisión:** el carrito pertenece a una **cookie de sesión opaca**.
  - Nombre `CARRITO`, valor aleatorio de 256 bits en base64url.
  - Atributos `HttpOnly`, `SameSite=Lax` y `Path=/api`. `Secure` se configura con
    `CARRITO_COOKIE_SEGURA` (por defecto `false` en local; `true` detrás de HTTPS).
  - Sin `Max-Age`: el navegador la borra al cerrarse, así que el carrito está ligado a la sesión del
    navegador.
  - La base de datos guarda solo el **SHA-256** del valor (`carrito.propietario_hash`, único). Quien
    lea la base no puede suplantar a nadie.
  - El carrito y sus líneas están en PostgreSQL y sobreviven a un reinicio del backend: es la respuesta
    a la pregunta 1 de clarify.
- **Frontera con 004 (`abcb5-ua`):** 004 sigue siendo dueño de:
  - hacer duradero el identificador de visitante (por ejemplo, dar `Max-Age` a la misma cookie o
    sustituirla);
  - la caducidad;
  - asociar el carrito a un usuario;
  - la combinación al iniciar sesión.

  Lo hará con sus migraciones (V30–V39), añadiendo columnas o tablas sin cambiar el comportamiento de
  003. Esta frontera se comunicó en #4. Se registrará como decisión en `docs/decisiones.md` cuando
  `abcb5-ua` la confirme, y se integrará después de 001 para no chocar con D06–D12, que aún no están en
  `main`.
- **Motivo:** el backend no guarda sesión en memoria (`STATELESS` en 001) y la pregunta 1 de clarify
  exige sobrevivir a reinicios. Un token propio, con su hash en la tabla, es lo mínimo que lo consigue
  y deja a 004 un punto de extensión claro.
- **Alternativas:**
  - `HttpSession` en memoria: se pierde al reiniciar, que es justo lo que descarta clarify.
  - Spring Session JDBC: añade dependencia y tablas genéricas. 004 tendría que rehacer igualmente la
    propiedad del carrito para usuarios.
  - Un identificador duradero ya en 003: invade el alcance de 004 (clarify Q1, segunda pregunta).

## R4 · Un solo carrito y cambios concurrentes (RULE-019, RULE-021)

- **Decisión:**
  - **Cookie al consultar.** `GET /api/carrito` sin cookie devuelve el carrito vacío y emite ya la
    cookie `CARRITO`, sin crear fila. La cabecera de la tienda hace esa consulta al cargar cada página
    (FR-017). Así, cuando el visitante pulsa «Añadir», el navegador ya tiene la cookie, y dos
    peticiones seguidas llevan el mismo propietario.
  - **Creación del carrito.** Se hace con `insert … on conflict (propietario_hash) do nothing` y
    después se lee la fila. Dos altas simultáneas acaban en el mismo carrito (escenario 6 de la US1).
  - **Cambios serializados.** Cada operación que modifica el carrito bloquea su fila
    (`select … for update`) dentro de la transacción. Después lee la cantidad **guardada** y aplica el
    cambio: «+» y «−» parten de esa cantidad (RULE-021, Cambio intencionado).
  - **Límites.** Se comprueban dentro de esa misma transacción: 99 por línea y 50 líneas.
  - **Protección en la base de datos.** El esquema impide una segunda línea del mismo libro
    (`unique (carrito_id, libro_id)`) y cantidades fuera de 1–99 (`check`).
  - **Doble clic.** El botón «Añadir» se desactiva mientras espera la respuesta.
- **Motivo:** el defecto del legacy (doble clic, dos carritos; dos pestañas que se pisan) se corrige
  en el servidor, que es lo que se puede probar con peticiones concurrentes.
- **Alternativas:**
  - Bloqueo optimista con versión: obliga a reintentar en el cliente.
  - Un `upsert` con aritmética en SQL para cada operación: más difícil de leer, y los límites
    necesitan igualmente la cuenta de líneas.

## R5 · Importes (RULE-004, RULE-005, RULE-020, RULE-026; D06)

- **Decisión:**
  - **Importe unitario.** `linea_carrito.importe_unitario numeric(10,2)` guarda el precio de venta
    que devuelve `CatalogoConsultas` en el momento de añadir. Ya viene con escala 2 y HALF_UP (D06) y
    no se vuelve a calcular (RULE-020).
  - **Importe de la línea.** `importe_unitario × cantidad`, con `BigDecimal` y escala 2 exacta: la
    cantidad es entera.
  - **Total.** La suma de los importes de línea, con escala 2. Con el carrito vacío vale `0.00`. No se
    guardan: se calculan en `CalculadoraImportesCarrito`, un solo sitio.
  - **Formato.** Los importes viajan como cadenas `Decimal2` (`"110.30"`), igual que en 001. El
    frontend los formatea en español (`110,30 €`) con `formato.ts` de 001, sin hacer cuentas.
  - **Límites.** `numeric(10,2)` admite el mayor total posible: 50 × 99 × 145,00 = 717 750,00.
- **Motivo:** constitución IV y D06. El total coincide por construcción con la suma de lo mostrado
  (FR-007, Cambio intencionado respecto a RULE-005).
- **Alternativas:** guardar los importes de línea y el total. Se descarta porque son derivados: se
  podrían desincronizar.

## R6 · Operaciones y contrato (FR-001 a FR-017)

- **Decisión:** API bajo `/api/carrito`. Cada operación devuelve el carrito completo, para que la
  interfaz muestre siempre el estado guardado (caso límite «Fallo del servicio»). El detalle está en
  [contracts/carrito.openapi.yaml](contracts/carrito.openapi.yaml).

  | Operación | Uso |
  |---|---|
  | `GET /carrito` | Ver el carrito, o vacío; emite la cookie si falta |
  | `POST /carrito/lineas` `{libroId, cantidad}` | Añadir; suma si el libro ya está (FR-005) |
  | `POST /carrito/lineas/{lineaId}/incremento` | «+» |
  | `POST /carrito/lineas/{lineaId}/decremento` | «−»; en 1 quita la línea |
  | `PUT /carrito/lineas/{lineaId}/cantidad` `{cantidad}` | Escribir la cantidad (FR-011) |
  | `DELETE /carrito/lineas/{lineaId}` | Quitar la línea (FR-012) |

- **Errores** (`problem+json`, D08):
  - 400 «Parámetros no válidos», con `errores[{campo: "cantidad" | "libroId", mensaje}]`, para una
    cantidad fuera de 1–99, una cantidad que no es un entero o un cuerpo mal formado;
  - 404 «Libro no encontrado» al añadir;
  - 404 «La línea ya no está en el carrito» cuando la línea no existe **o es de otro carrito**: no se
    revela cuál de los dos casos es (FR-015, RULE-022);
  - 409 «Cantidad máxima alcanzada» cuando la suma pasa de 99;
  - 409 «Carrito lleno» al añadir un libro nuevo a un carrito con 50 líneas.

  En todos los casos el carrito no cambia.
- **Motivo:** «+» y «−» son operaciones relativas sobre la cantidad guardada (RULE-021). Si fueran
  un `PUT` con el valor calculado en el navegador, volvería el defecto de las dos pestañas.
- **Alternativas:** un `PATCH` genérico con la operación en el cuerpo. Se descarta porque es menos
  explícito en OpenAPI y en las pruebas.

## R7 · Seguridad (FR-013, FR-014; constitución V)

- **Decisión:**
  - Se abren sin cuenta (RULE-010, Cambio intencionado) solo las seis operaciones de R6. Todo lo demás
    sigue denegado por defecto.
  - CSRF: las cuatro operaciones que modifican exigen la cabecera `X-XSRF-TOKEN` (D08). Sin ella, 403
    y nada cambia.
  - La cookie `CARRITO` es `HttpOnly`, así que el JavaScript de la página no puede leerla.
  - Las respuestas del carrito llevan `Cache-Control: no-store`.
  - El cuerpo de las peticiones está limitado: el proxy ya fija 1 MB, y el backend valida el esquema.
  - La prueba de solo lectura del catálogo (RULE-017) sigue pasando: el carrito no escribe en el
    catálogo.
- **Motivo:** denegación por defecto y CSRF ya establecidos en 001. El aislamiento entre carritos es
  un requisito P0 (RULE-022) y se prueba con dos cookies.

## R8 · Migración (rango de 003: V20–V29)

- **Decisión:** `V20__carrito_esquema.sql` crea `carrito` y `linea_carrito` ([data-model.md](data-model.md)).
  No carga datos: el legacy no guarda carritos más allá de la sesión (RULE-022). Se reservan
  V21–V29 para correcciones.
- **Motivo:** constitución VI (rango de migraciones por especificación).

## R9 · Interfaz (FR-001, FR-009 a FR-012, FR-017, FR-018)

- **Decisión:**
  - **`/carrito`.** Página con componentes de cliente: llama a `/api/carrito` desde el navegador, con
    la cookie, a través del proxy. Va `noindex` y sin caché. Muestra:
    - una tabla accesible con las líneas, en orden de alta: título con enlace a la ficha, miniatura,
      importe unitario, cantidad con «−», campo y «+», importe de línea y «Quitar»;
    - el total;
    - el estado vacío («Tu carrito está vacío», total 0,00 €);
    - los mensajes de error de `problem+json`.
  - **Anuncios.** Los cambios de importes y total se anuncian con una región `aria-live="polite"`.
  - **`IndicadorCarrito`.** Componente de cliente en la cabecera. Sustituye al enlace fijo «Mi
    carrito» de 001: solo aparece con unidades > 0 y muestra el número (FR-017, RULE-029). Lo actualiza
    un evento del navegador cuando cambia el carrito.
  - **`AnadirAlCarrito`.** Componente para la ficha (002): campo de cantidad que empieza en 1 (1–99),
    botón que se desactiva mientras espera, y confirmación con enlace a «Mi carrito», anunciada con
    `role="status"` (FR-001, clarify Q2).
  - **Integración en la ficha.** `abcb5-ua` coloca `AnadirAlCarrito` en la ficha, en el sitio que
    reserva su FR-011. `aggg15` entrega el componente con sus pruebas.
- **Motivo:** la cookie `CARRITO` solo la tiene el navegador. Los componentes de servidor de Next
  llaman al backend por la red interna, sin las cookies del visitante (`lib/api.ts` de 001), así que el
  carrito no puede pintarse en el servidor.
- **Alternativas:** reenviar las cookies desde los componentes de servidor. Se descarta porque añade
  complejidad y riesgo de mezclar visitantes en caché, sin ventaja para una página `noindex`.

## R10 · Pruebas (constitución III y VI)

- **Decisión:**
  - **Pruebas de integración** con JUnit, MockMvc y Testcontainers (PostgreSQL 18). Cada regla P0 lleva
    su prueba nombrada **antes** de la implementación:
    - RULE-004, RULE-005 y RULE-026: importes de los escenarios de la US1 (53.34, 116.42, 55.15 y
      110.30) y total vacío `0.00`;
    - RULE-009: 0, −3, 100, vacío, «abc» y «1.5» → 400;
    - RULE-010: un visitante sin cuenta añade;
    - RULE-019: 10 altas concurrentes con la misma cookie → 1 carrito;
    - RULE-020: precio congelado tras cambiar el descuento, y suma a la misma línea;
    - RULE-021: «+», «−», 1 → se quita, 99 → 409, y la cantidad de partida es la guardada;
    - RULE-022: aislamiento entre dos cookies, y el carrito recuperado tras vaciar la caché de JPA, que
      equivale a un reinicio en el nivel de datos;
    - RULE-029: `unidades`.
  - **SC-001:** prueba de propiedades sin dependencias nuevas. Un generador con semilla fija crea 100
    carritos al azar sobre los 60 libros y se comprueba que el total es la suma de las líneas.
  - **Playwright** con axe en 375, 768 y 1280 px. `e2e/carrito.spec.ts` recorre: añadir dos libros,
    «+», «−», escribir una cantidad, quitar una línea, vaciar el carrito, solo con teclado y con el
    indicador.
    - Mientras la ficha de 002 no tenga el botón, el recorrido añade con `page.request` contra la API
      (con CSRF) y prueba el resto desde `/carrito`.
    - El carrito tiene estado, así que el recorrido se ejecuta **solo contra la pila**
      (`E2E_BASE_URL`), no contra el doble de pruebas de #22.
  - **Reinicio real:** `quickstart.md` lo comprueba reiniciando el contenedor del backend.

## R11 · Reparto de 003

- **Decisión (propuesta, pendiente de confirmar en #4):** el mismo esquema que 001 (#17).
  - `aggg15` hace el backend, la migración y la documentación.
  - `abcb5-ua` hace la interfaz en `003-frontend-carrito`, con PR hacia la rama de 003: `lib/carrito.ts`,
    la página, el indicador, `AnadirAlCarrito`, Vitest y Playwright.
  - `abcb5-ua` coloca además el componente en su ficha.
  - Ambas pistas avanzan en paralelo contra el contrato ([reparto.md](reparto.md)).
- **Motivo:** el reparto equitativo pedido en #17. `docs/agrupamiento.md` asigna 003 a `aggg15` como
  responsable, y eso se mantiene: `aggg15` coordina, abre la PR y responde de la especificación.
- **Alternativas:** que `aggg15` lo haga todo y `abcb5-ua` solo revise. Se descarta porque
  desequilibra la autoría, como pasó al principio de 001.
