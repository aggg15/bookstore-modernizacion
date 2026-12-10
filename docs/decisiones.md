# Decisiones del proyecto

Registro de decisiones con fecha y motivo. Las decisiones funcionales de cada especificación se
concretan en la sección *Clarifications* de su `spec.md`; aquí se recogen las transversales.

## Decisiones tomadas

| ID | Fecha | Decisión | Motivo |
|---|---|---|---|
| D01 | 2026-11-25 | Agente: **Claude Code**, con el plugin oficial `code-modernization@claude-plugins-official` y Spec Kit 1.0.11 inicializado con `--integration claude` (skills en `.claude/skills/`). El plugin adaptado a OpenCode de Moodle no se usa. | Elección del grupo; el enunciado admite Claude Code u OpenCode. |
| <a id="d02"></a>D02 | 2026-11-25 | Segundo módulo: **Carrito**. | Es el recomendado por el enunciado; solo depende de Catálogo (el precio de venta sale del libro); sus reglas son de cálculo y verificables (precio unitario, cantidades, totales) y el cambio intencionado principal está bien delimitado: carrito persistente en PostgreSQL en lugar de H2 de sesión. |
| D03 | 2026-11-25 | El legacy no se versiona. Cada clon lo copia en `legacy/BookStore` con `tools/preparar-legacy.sh`, que lo verifica contra `tools/legacy-BookStore.sha256` (1536 ficheros). | Ocupa 59 MB (47 MB de JAR) y no puede ir en el zip ni en el historial de `.git`; el manifiesto garantiza que los dos integrantes citan las mismas líneas. |
| D04 | 2026-11-25 | Protección del legacy: regla `deny Edit(/legacy/**)` en `.claude/settings.json` (la del enunciado) y comprobación en CI de que no hay ficheros de `legacy/` en Git. | Regla de oro del enunciado. La regla de Claude Code no cubre scripts que escriban por su cuenta: no ejecutar herramientas que modifiquen `legacy/`. |
| D05 | 2026-11-25 | Reparto mixto de dos especificaciones por persona (ver [agrupamiento](agrupamiento.md)). | Ambos integrantes trabajan en los dos módulos. |
| D06 | 2026-12-10 | **P04:** importes en euros. El precio de venta (RULE-001) se calcula con `BigDecimal` y se redondea a 2 decimales HALF_UP al calcularlo; ese valor es el que se muestra en 002 y el importe unitario de las líneas del carrito en 003, cuyos importes y total se calculan sobre él. Propuesta de `abcb5-ua` (#17), confirmada por `aggg15`. | Las líneas y el total cuadran con los precios que ve el cliente. **Cambio intencionado:** el legacy guarda el precio sin redondear (55.1544) y redondea al mostrar, así que 2 × 55.1544 se ve 110.31 y ahora será 2 × 55.15 = 110.30. 003 lo documenta. En los 60 libros, HALF_UP y HALF_EVEN dan el mismo resultado. |
| D07 | 2026-12-10 | La migración de 001 (V1–V9) crea también las tablas que usa 002 (libro, autor, libro–autor, comentario y reseña), con `trim` del ISBN y las restricciones de RULE-014: ISBN único, precio de lista ≥ 0 y descuento entre 0 y 100. | Petición de `abcb5-ua` (#17) para que 002 no dependa de otra migración. Los 60 libros del legacy cumplen las tres restricciones (comprobado sobre `data.sql`). |
| D08 | 2026-12-10 | Spring Security con `CookieCsrfTokenRepository` (cookie `XSRF-TOKEN`, cabecera `X-XSRF-TOKEN`) y errores de la API en formato `application/problem+json`. Se concreta en el plan de 001. | El cliente del frontend base (#19) ya cuenta con ello; es el esquema estándar para una SPA servida tras el mismo proxy. |
| D09 | 2026-12-10 | Una PR con el CI en verde y la aprobación del otro integrante se integra ese mismo día. | Propuesta de `abcb5-ua` (#17), aceptada por `aggg15`: evitar días perdidos en trámites. |
| D10 | 2026-12-10 | **P01:** interfaz en Next.js (App Router) con componentes de servidor. Portada, categoría y búsqueda tienen dirección propia. | Lo fija el enunciado. Además, el HTML generado en el servidor hace las páginas del catálogo indexables y enlazables (FR-019 de 001). Ver `specs/001-catalogo-navegacion/research.md` R11. |
| D11 | 2026-12-10 | **P06:** entorno único con Docker Compose (proxy, frontend, backend y PostgreSQL con volumen) y comprobaciones de salud. Sin copias de seguridad ni objetivos de recuperación: los datos se regeneran con Flyway. | El enunciado pide arrancar con `docker compose up -d --build` en una máquina limpia, sin producción real. R12 de 001. |
| D12 | 2026-12-10 | **P07:** Temurin 25.0.5+8, Spring Boot 4.2.0 (con las versiones que gestiona), Spring Modulith 2.2.0, springdoc-openapi 3.2.1, PostgreSQL 18.7, Next.js 16.5.1, React 19.3.1, Tailwind CSS 4.3.3 y Node.js 24.21.0. Solo se actualizan parches de la misma línea, en una PR propia. | Últimas versiones con soporte de las líneas que fija la constitución, consultadas el 2026-12-10. R1 de 001. |
| D13 | 2026-12-10 | Frontera entre 003 y 004 para el carrito: 003 lo guarda en PostgreSQL ligado a una cookie de sesión `CARRITO` (opaca, `HttpOnly`, `SameSite=Lax`, `Secure` por variable de entorno; en la base de datos solo su SHA-256), así que sobrevive a un reinicio del servidor. 004 lo hace duradero (identificador de visitante que sobrevive a cerrar el navegador), lo asocia al usuario, lo caduca y lo combina al iniciar sesión, con sus migraciones V30–V39 y sin cambiar el comportamiento de 003. Propuesta de `aggg15` (R3 de 003), confirmada por `abcb5-ua` en #4. | Clarify de 003: el carrito no debe perderse al reiniciar y el backend no guarda sesión en memoria. Deja a 004 un punto de extensión claro sin invadir su alcance (P03). `specs/003-carrito-articulos/research.md` R3. |
| D14 | 2026-12-10 | **P03:** el carrito de visitante sobrevive a cerrar el navegador y caduca a los 30 días sin cambios; el de un cliente pertenece a su cuenta y no caduca. Al iniciar sesión se juntan las líneas de los dos carritos; si un libro está en los dos, se suman las cantidades con el importe unitario de la cuenta, dentro de los límites de 003. Decisión de `abcb5-ua` en la spec de 004. | Nadie pierde lo que tenía en ninguno de los dos carritos, y es la misma regla que 003 aplica al añadir un libro que ya está. **Cambio intencionado** (RULE-022): en el legacy el carrito es de la sesión HTTP. `specs/004-carrito-persistente/spec.md` FR-003 y FR-006. |
| D15 | 2026-12-10 | **P05:** las cuentas del legacy no se migran. Solo hay cuentas de prueba de cliente, creadas al instalar la tienda y explicadas en el `README.md`, con contraseñas configuradas al instalar y guardadas con un resumen adaptativo; no hay alta de cuentas. Decisión de `abcb5-ua` en la spec de 004. | Las contraseñas del legacy están en claro (O11) y la identidad es solo la pieza mínima que necesita el carrito. `specs/004-carrito-persistente/spec.md` FR-005. |
| D16 | 2026-12-10 | Sesión del cliente propia: cookie `SESION` (`HttpOnly`, `SameSite=Lax`, sin `Max-Age`) con un token aleatorio de 256 bits, y tabla `sesion` con su SHA-256, el usuario y el último uso. Caduca tras 30 minutos sin actividad y se borra al cerrar sesión. Decisión de `abcb5-ua` en el plan de 004. | El backend es `STATELESS` (001): la sesión debe sobrevivir a un reinicio, como el carrito, y cerrar sesión debe invalidarla de verdad (FR-009). Mismo patrón que la cookie `CARRITO` (D13) y sin dependencias nuevas (D12). Descartadas `HttpSession`, Spring Session JDBC y JWT. `specs/004-carrito-persistente/research.md` R3. |
| D17 | 2026-12-10 | Cuentas de prueba `cliente1`–`cliente9` creadas al arrancar, con la contraseña de la variable `CUENTAS_PRUEBA_CONTRASENA` guardada con bcrypt. `.env.example` trae un valor de ejemplo, como `POSTGRES_PASSWORD`. Decisión de `abcb5-ua` en el plan de 004. | F6 pide arrancar con `cp .env.example .env` sin pasos manuales, y D15 que no se migren las cuentas del legacy. La contraseña no está en el código ni en la base de datos; el ejemplo es configuración local, igual que la de PostgreSQL. Hay nueve cuentas para que los recorridos en tres anchos no compartan carrito. R4. |
| D18 | 2026-12-10 | La identidad mínima va en `bookstore.comun.identidad`, dentro del módulo abierto `comun`. Iniciar y cerrar sesión (`/api/sesion`) está en `carrito`, porque combina carritos. Decisión de `abcb5-ua` en el plan de 004. | No es un tercer módulo funcional (CLAUDE.md, `docs/agrupamiento.md`). La usan Carrito (004) y Catálogo (historia 3 de 002) sin dependencias nuevas entre módulos. R9. |
| D19 | 2026-12-10 | Las referencias de `valoracion.usuario_id` y `comentario.autor_id` (V10 de 002) a `usuario` se crean en `V30` de 004, no en el rango de 002. Decisión de `abcb5-ua` en el plan de 004. | Flyway ejecuta las versiones en orden: una V12 con esas referencias fallaría en una base nueva, porque `usuario` aún no existe. La historia 3 de 002 ya no necesita ninguna migración. R10. |

## Decisiones pendientes (apartado 13 de `arquitectura-destino.md`)

Se resuelven con `/speckit-clarify` en la especificación indicada y se registran aquí al cerrarse.

| ID | Decisión pendiente | Dónde se resuelve | Estado |
|---|---|---|---|
| P01 | Next.js frente a React con Vite (uso público de la tienda y posicionamiento) | 001 | Cerrada: D10 |
| P02 | Alcance funcional de pedidos, estados e informes | Fuera de alcance (Pedidos e Informes no se modernizan); confirmar en 004 qué pasa con «Confirm» | Abierta |
| P03 | Política de carritos de visitantes, expiración y combinación al iniciar sesión | 004 | Cerrada: D14 |
| P04 | Moneda, precisión y reglas de redondeo | 002 (precio y ahorro) y 003 (importes) | Cerrada: D06 |
| P05 | Migración de usuarios y credenciales | 004 (pieza mínima de identidad) | Cerrada: D15 |
| P06 | Entorno de producción, copias de seguridad y objetivos de recuperación | 001 (compose) | Cerrada: D11 |
| P07 | Versiones exactas de las dependencias y estrategia de actualización | 001 (plan) | Cerrada: D12 |

## Observaciones previas del legacy (revisión manual, 2026-11-25)

Lectura directa del código antes de ejecutar el plugin. Son **hipótesis para contrastar** con
`analysis/BookStore/BUSINESS_RULES.md` durante la revisión de reglas; no son reglas confirmadas.
Rutas relativas a `legacy/BookStore/`.

| # | Observación | Evidencia | Afecta |
|---|---|---|---|
| O01 | Precio de venta = precio de lista − precio de lista × descuento / 100 (el descuento es un porcentaje). Ahorro = precio de lista − precio de venta. | `WEB-INF/descr/sql/structure.sql` (vistas `BOOK_PRICE_VIEW`, `BOOK_SAVING_VIEW`); `WEB-INF/descr/mathu2.descr`, `mathu1.descr` | 002, 003 |
| O02 | `mathu1` («Compute Saving») declara las variables `Price` y `Listing Price`, pero su expresión usa `Listprice - Price`: posible desajuste. | `WEB-INF/descr/mathu1.descr` | 002 |
| O03 | Importes en `double` (no decimal) en libro, carrito y pedido. | `structure.sql`, `WEB-INF/classes/session_vdb.prepare.sql` | 002, 003 |
| O04 | En la página de inicio las categorías salen en una lista plana ordenada por nombre (20 por bloque), sin niveles padre/hija; los libros solo cuelgan de subcategorías. | `WEB-INF/descr/hinu1.descr`; `page14.jsp` | 001 |
| O05 | La búsqueda (título, ISBN y autores, `LIKE %…%` sin distinguir mayúsculas) solo existe en las páginas de administración; el cliente no tiene buscador. | `WEB-INF/descr/pwu3.descr`, `pwu15.descr` | 001 |
| O06 | En la ficha, los botones «Buy» y «Comment» solo se muestran con sesión iniciada: un visitante no puede añadir al carrito. | `WEB-INF/descr/page21.descr` (condición `cexpr17`) | 002, 003, 004 |
| O07 | Al añadir, la línea guarda el precio de venta del momento (`UNITARY_AMOUNT`). Añadir de nuevo el mismo libro crea otra línea en lugar de sumar cantidad. | `WEB-INF/descr/cru7.descr`, `seu20.descr`, `icu68.descr` | 003 |
| O08 | Los botones +/− suman o restan 1; si la cantidad llega a 0 la línea se borra. La cantidad al añadir solo es obligatoria (sin rango). | `WEB-INF/descr/groovy/addORremovefromcart.groovy`; `enu2.descr` | 003 |
| O09 | El carrito vive en H2 en memoria de sesión, aislado por `WROWNERID`. | `WEB-INF/classes/session_vdb.hibernate.cfg.xml`; `cart/Cart.hbm.xml` | 004 |
| O10 | Al confirmar se crean el pedido y sus líneas y se borra el carrito; `ORDER_ITEM` no guarda precio (el total se recalcula con el precio actual). | `cru3.descr` → `cru5.descr` → `dlu4.descr` → `dlu5.descr`; vista `ORDER_ITEM_PARTIAL_AMOUNT_VIEW` | 004 (límite con Pedidos) |
| O11 | Contraseñas en claro en los datos iniciales y credencial de Derby escrita en la configuración. | `WEB-INF/descr/sql/data.sql`; `WEB-INF/classes/db5.hibernate.cfg.xml` | 004 |
