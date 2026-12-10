# Research: Carrito persistente (004)

Fase 0 de `/speckit-plan`. La spec no tiene dudas abiertas (`004-clarify`, D14 y D15). Este documento
fija cómo se construye y por qué. Parte de lo que dejó 003: carrito en PostgreSQL, cookie `CARRITO`
con su SHA-256 en la base de datos y las seis operaciones de `/api/carrito` (D13).

## R1 · Identificador de visitante duradero (FR-001, FR-002)

- **Decisión:** la misma cookie `CARRITO` de 003 pasa a tener `Max-Age` de 30 días. Se reemite con
  `Max-Age` completo cada vez que el carrito cambia (añadir, cantidad, quitar), así que dura lo mismo
  que el carrito (FR-003). Mantiene `HttpOnly`, `SameSite=Lax`, `Path=/api` y `Secure` por variable.
  En la base de datos sigue estando solo su SHA-256.
- **Motivo:** D13 dice que 004 hace duradero el identificador sin cambiar el comportamiento de 003. Un
  `Max-Age` es el cambio mínimo: los carritos de visitante ya creados siguen siendo válidos.
- **Alternativas:** una cookie nueva `VISITANTE` (dos identificadores para lo mismo); guardarlo en
  `localStorage` (legible desde JavaScript, contradice FR-002).

## R2 · Caducidad del carrito de visitante (FR-003)

- **Decisión:**
  - `carrito.actualizado_en` (nuevo) se pone a `now()` en cada cambio, en la misma transacción.
  - Un carrito de visitante con `actualizado_en` anterior a 30 días se trata como inexistente: la
    operación que lo encuentra lo borra y sigue como si no hubiera carrito.
  - Además, una tarea programada (`@Scheduled`, cada hora) borra los caducados que nadie ha vuelto a
    pedir.
  - Los carritos de cuenta (`usuario_id` no nulo) no caducan.
  - El plazo es configurable (`bookstore.carrito.caducidad-visitante`, por defecto `P30D`) para poder
    probarlo.
- **Motivo:** la comprobación en cada acceso garantiza que un carrito caducado nunca se ve, aunque la
  tarea no haya pasado. La tarea cumple «la tienda lo elimina» sin depender de que el visitante vuelva.
- **Alternativas:** solo la tarea (entre dos pasadas se vería un carrito caducado); `pg_cron` (otra
  extensión en la imagen de PostgreSQL).

## R3 · Sesión del cliente (FR-005, FR-009, FR-012) · D16

- **Decisión:** sesión propia con el mismo patrón que la cookie `CARRITO`:
  - al iniciar sesión se genera un token aleatorio de 256 bits, que va en la cookie `SESION`, sin
    `Max-Age`: el navegador la borra al cerrarse;
  - la cookie es `HttpOnly`, `SameSite=Lax` y `Path=/api`, con `Secure` según la variable de entorno;
  - la tabla `sesion` guarda el SHA-256 del token, el usuario y `ultimo_uso`;
  - un filtro de Spring Security (`FiltroSesion`) busca la sesión de cada petición. Si `ultimo_uso` es
    de hace más de 30 minutos (`bookstore.sesion.inactividad`, por defecto `PT30M`), la borra y trata la
    petición como de un visitante. Si no, actualiza `ultimo_uso` y pone en el contexto de seguridad un
    `Cliente(id, nombreUsuario)`.
- **Motivo:**
  - El backend de 001 es `STATELESS` y no tiene sesión HTTP en memoria.
  - Con la tabla, la sesión sobrevive a un reinicio igual que el carrito.
  - Cerrar sesión la invalida de verdad (se borra la fila), que es lo que corrige FR-009.
  - No añade dependencias (D12).
  - El token es nuevo en cada inicio de sesión, así que no se puede fijar de antemano (FR-012).
- **Detalle de implementación:** el filtro guarda el contexto en el repositorio de la petición
  (`RequestAttributeSecurityContextRepository`), y la configuración lo usa como repositorio de contextos.
  Si no, la gestión de sesiones de Spring Security, con `STATELESS`, toma cada petición con sesión por un
  inicio de sesión nuevo y rota el token CSRF en cada una. Lo comprueba `AutenticacionIT` · «FR-012 con
  sesión, el token CSRF no cambia en cada petición».
- **Alternativas:**
  - `HttpSession` en memoria: se pierde al reiniciar y obliga a quitar `STATELESS`.
  - Spring Session JDBC: una dependencia nueva y tablas genéricas para lo mismo.
  - JWT: no se puede invalidar al cerrar sesión sin una lista de revocados, que vuelve a ser una tabla.

## R4 · Cuentas y contraseñas (FR-005, FR-011, SC-007) · D15, D17

- **Decisión:**
  - Tabla `usuario` con `nombre_usuario` único, `contrasena_hash`, `intentos_fallidos` y
    `bloqueado_hasta`.
  - El resumen se calcula con `PasswordEncoderFactories.createDelegatingPasswordEncoder()` de Spring
    Security, que usa bcrypt (adaptativo) y guarda el prefijo `{bcrypt}`.
  - Las cuentas de prueba las crea al arrancar `CuentasPrueba`, un `ApplicationRunner`:
    - los nombres salen de `CUENTAS_PRUEBA`, por defecto de `cliente1` a `cliente9`;
    - todas usan la contraseña de `CUENTAS_PRUEBA_CONTRASENA`, y si cambia se actualiza el resumen;
    - si la contraseña está vacía, no se crea ninguna cuenta.
  - `.env.example` trae un valor de ejemplo, igual que `POSTGRES_PASSWORD`, para que
    `cp .env.example .env` y `docker compose up` basten (F6). Fuera de local se cambia.
- **Motivo:**
  - Las cuentas del legacy no se migran, porque sus contraseñas están en claro (O11, D15).
  - Ninguna contraseña queda en la base de datos ni en el repositorio fuera del ejemplo de
    configuración, como ya se hace con la de la base de datos.
- **Bloqueo (FR-011):** tras 5 fallos seguidos, `bloqueado_hasta = now() + 15 min`. Mientras dura, se
  responde lo mismo que con una contraseña incorrecta. Un acierto pone el contador a 0.
- **Mensaje único (US2 esc. 2):** usuario inexistente, contraseña incorrecta y cuenta bloqueada dan
  el mismo 401 «Usuario o contraseña incorrectos». Con un usuario inexistente también se calcula un
  bcrypt, para que el tiempo de respuesta no revele si existe.

## R5 · A quién pertenece el carrito (FR-008, FR-010)

- **Decisión:**
  - `carrito` gana `usuario_id` (único y con referencia a `usuario`), y `propietario_hash` pasa a
    admitir nulos.
  - Una restricción `check` exige exactamente uno de los dos: un carrito es de un visitante o de una
    cuenta, nunca de ambos.
  - En el módulo Carrito, `Propietario` es un tipo cerrado (`Visitante(hash)` | `Cuenta(usuarioId)`).
    El controlador lo decide así: si hay un `Cliente` en el contexto de seguridad, la cuenta; si no,
    la cookie `CARRITO`.
  - `CarritoServicio` y `CarritoRepositorio` reciben el `Propietario` en lugar del hash.
- **Motivo:** se cambia a quién pertenece el carrito sin tocar las líneas, los límites ni los importes
  de 003 (D13). Con sesión, la cookie `CARRITO` no se usa, así que nadie con sesión puede tocar un
  carrito de visitante ni al revés.

## R6 · Combinar al iniciar sesión (FR-006, FR-007) · D14

- **Decisión:** `POST /api/sesion`, en una sola transacción:
  1. comprueba las credenciales (R4);
  2. crea el carrito de la cuenta si no existe (`on conflict (usuario_id) do nothing`) y lo bloquea;
  3. bloquea el carrito de visitante de la cookie `CARRITO`, si hay uno y no ha caducado;
  4. recorre sus líneas en orden de alta:
     - si el libro ya está en la cuenta, suma las cantidades y conserva el importe de la cuenta. Si
       pasa de 99, se queda en 99 y anota un aviso con las unidades que no caben;
     - si no está y hay sitio (menos de 50 líneas), crea la línea con el título, la miniatura y el
       importe congelados del visitante. Si no hay sitio, anota un aviso;
  5. borra el carrito de visitante y crea la sesión (R3).

  La respuesta trae el usuario, el carrito de la cuenta y la lista de avisos. Borra la cookie
  `CARRITO` (`Max-Age=0`) y pone la cookie `SESION`.
- **Orden de bloqueo:** siempre la cuenta antes que el visitante, así que dos inicios de sesión a la
  vez no se bloquean mutuamente. El segundo ya no encuentra el carrito de visitante y no suma nada dos
  veces (caso límite de la doble pulsación).
- **Motivo:** es la regla de 003 de «sumar a la línea existente» (FR-005), aplicada a dos carritos, y
  nunca se pierde una línea de la cuenta (FR-007).

## R7 · Cerrar sesión (FR-009, US3) y otra cuenta sin cerrar (caso límite)

- **Decisión:** `DELETE /api/sesion` borra la fila de `sesion` y responde con `SESION` y `CARRITO`
  caducadas (`Max-Age=0`). La siguiente petición del navegador es la de un visitante nuevo, sin
  carrito. Iniciar sesión con otra cuenta sin haber cerrado la anterior borra primero la sesión
  anterior de ese navegador.
- **Pestañas abiertas:** tras cerrar sesión, una operación sobre una línea de la cuenta llega sin
  sesión, así que actúa sobre el carrito de visitante, donde esa línea no existe: 404 «La línea ya no
  está en el carrito», sin cambios (US3 esc. 3).

## R8 · Seguridad y CSRF (FR-012, FR-013)

- **Decisión:**
  - Se abren `GET`, `POST` y `DELETE /api/sesion`; todo lo demás sigue igual (denegación por defecto).
  - `POST` y `DELETE` exigen el token CSRF de D08. El frontend obtiene la cookie `XSRF-TOKEN` con
    `GET /api/sesion` antes de enviar el formulario.
  - Las respuestas llevan `Cache-Control: no-store`.
  - Los errores son `problem+json`, sin detalles internos.
- **Pruebas:** con la cookie `XSRF-TOKEN` y la cabecera `X-XSRF-TOKEN`, nunca `csrf()` de
  spring-security-test (incidencia de 003).

## R9 · Dónde vive la identidad (constitución II) · D18

- **Decisión:**
  - **`bookstore.comun.identidad`**, en el módulo abierto `comun`. Contiene el usuario, la sesión, el
    filtro, `Cliente` y `CuentasPrueba`, y lo usan Carrito (004) y Catálogo (historia 3 de 002, para
    comentar y valorar).
  - **`bookstore.carrito`**, por su parte, tiene `SesionControlador` (`/api/sesion`), porque iniciar
    sesión combina carritos y la combinación es una regla del carrito.
- **Motivo:** la identidad es la «pieza mínima» del alcance (CLAUDE.md, `docs/agrupamiento.md`): no se
  documenta como un tercer módulo funcional. `comun` ya es la pieza compartida, así que no aparecen
  dependencias nuevas entre módulos.

## R10 · Migración V30 y orden de Flyway · D19

- **Decisión:** `V30__identidad_y_carrito_persistente.sql`, en el rango de 004 (V30–V39):
  - `usuario` y `sesion`;
  - en `carrito`: `usuario_id`, `actualizado_en`, `propietario_hash` nulo y la restricción `check`;
  - las referencias de `valoracion.usuario_id` y `comentario.autor_id` (V10 de 002) a `usuario`.
- **Motivo:** V10 se creó sin esas referencias porque la tabla `usuario` aún no existía. Si se añaden
  en una migración del rango de 002 (V12), una base nueva la ejecutaría antes que V30 y fallaría. Por
  eso van aquí, y la historia 3 de 002 ya no necesita ninguna migración propia.

## R11 · Interfaz (FR-005, FR-013) y recorridos

- **Página `/iniciar-sesion?volver=/ruta`:**
  - formulario con «Usuario» y «Contraseña», con etiquetas y `autocomplete`;
  - el error se muestra con `role="alert"`;
  - tras iniciar sesión, vuelve a `volver` si es una ruta de la tienda (empieza por una sola `/`); si
    no, a la portada;
  - los avisos de la combinación se guardan en `sessionStorage` y los muestra `AvisosSesion` en la
    página de destino, con `role="status"`.
- **Cabecera:**
  - `EstadoSesion` muestra «Iniciar sesión» (con `volver` igual a la página actual), o
    «Hola, cliente1» con el botón «Cerrar sesión»;
  - al cambiar la sesión se emite `carrito-cambiado` con el carrito nuevo, para que el indicador de
    003 se actualice.
- **Playwright (`e2e/carrito-persistente.spec.ts`, contra la pila):**
  - **cerrar el navegador** se simula con un contexto nuevo que solo recibe las cookies con
    `expires` (las de sesión no pasan);
  - **iniciar sesión** se hace con `cliente1` y la contraseña de `E2E_CONTRASENA`, por defecto la de
    `.env.example`.
- **Cuentas en las pruebas:**
  - el carrito de una cuenta es el mismo en todos los navegadores, y Playwright ejecuta los tres anchos
    a la vez;
  - por eso cada recorrido usa una cuenta distinta para cada ancho (`cliente1`–`cliente6`) y empieza
    vaciando su carrito por la API;
  - `cliente7`–`cliente9` quedan para el recorrido cruzado de F6, uno por ancho; cualquiera sirve
    para probar a mano.
