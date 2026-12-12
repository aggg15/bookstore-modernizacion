# Feature Specification: Carrito persistente

**Feature Branch**: `004-carrito-persistente`

**Created**: 2026-12-10

**Status**: Draft

**Input**: User description: "Especificación 004 · Carrito persistente (issue #5, responsable abcb5-ua,
revisa aggg15). Carrito guardado para usuarios y visitantes: identificador de visitante duradero,
caducidad y combinación al iniciar sesión. Incluye la pieza mínima de identidad que necesita (iniciar
y cerrar sesión), documentada como tal: no es un tercer módulo. Decisiones pendientes P02, P03 y P05;
observaciones O06, O09, O10 y O11."

**Fuentes**:

- `analysis/BookStore/BUSINESS_RULES.md`: P0 RULE-019 y RULE-022 (corregidas en la revisión humana) y
  RULE-010; además RULE-029.
- `docs/memoria.md` §2.3: revisión de las P0 de 004 contra la aplicación en ejecución (8088).
- `docs/decisiones.md`: P02, P03 y P05 (abiertas al especificar; después cerradas en D20, D14 y D15),
  D08 (CSRF por cookie); O06, O09, O10 y O11.
- `legacy/BookStore/docs/arquitectura-destino.md` §7 (carrito persistente) y §8 (seguridad).
- `specs/003-carrito-articulos/spec.md` (FR-013 y su research R3): 003 ya guarda el carrito en la
  tienda, ligado a la sesión del navegador. 004 cambia a quién pertenece y cuánto dura.

## Alcance

- **Dentro:**
  - que el carrito de un visitante sobreviva a cerrar el navegador (identificador de visitante
    duradero) y su caducidad;
  - iniciar y cerrar sesión con una cuenta de cliente (pieza mínima de identidad);
  - que el carrito de un cliente quede asociado a su cuenta y lo vea en cualquier navegador;
  - combinar el carrito de visitante con el de la cuenta al iniciar sesión;
  - que cerrar sesión deje el navegador sin el carrito del cliente.
- **Fuera (003, `aggg15`):** qué se puede hacer con el carrito: añadir, cambiar cantidades, quitar,
  importes, total y el enlace «Mi carrito». 004 no cambia esas reglas.
- **Fuera del proyecto:**
  - confirmar el pedido (Pedidos no se moderniza, P02);
  - crear cuentas desde la tienda («Sign Up»), la administración de usuarios, grupos y permisos, y
    el perfil del cliente (Identidad completa);
  - recuperar o cambiar la contraseña.

## Clarifications

### Session 2026-12-10

Decididas por `abcb5-ua` al redactar la especificación, porque eran las decisiones abiertas P03 y P05
de `docs/decisiones.md`:

- Q: ¿Cuánto tiempo sin cambios tarda en caducar un carrito, y caduca también el de un cliente?
  → A: El de visitante caduca a los 30 días sin cambios; el de cliente no caduca (FR-003, P03).
- Q: ¿Se pueden crear cuentas desde la tienda, como el «Sign Up» del legacy? → A: No. Solo hay
  cuentas de prueba creadas al instalar la tienda y explicadas en el `README.md` (FR-005, P05).
- Q: Al iniciar sesión, ¿cómo se combinan el carrito de visitante y el de la cuenta, y qué pasa si
  el mismo libro está en los dos? → A: Se juntan las líneas. Si un libro está en los dos, se suman
  las cantidades y la línea conserva el importe unitario que tenía en la cuenta (FR-006, P03).

Sesión de `/speckit-clarify`:

- Q: ¿Cuánto debe durar la sesión de un cliente que ha iniciado sesión? → A: Se cierra tras 30
  minutos sin actividad o al cerrar el navegador; no hay «Recordarme» (FR-009).
- Q: Después de iniciar sesión, ¿adónde debe llevar la tienda al cliente? → A: A la página desde la
  que pulsó «Iniciar sesión», que ya muestra que está identificado; si la combinación ajustó algo, el
  aviso sale allí (FR-005, FR-007).

## User Scenarios & Testing *(mandatory)*

### User Story 1 - El carrito del visitante sigue ahí al volver (Priority: P1)

Un visitante sin cuenta añade libros a su carrito, cierra el navegador y vuelve otro día con el mismo
navegador: su carrito sigue igual, con las mismas líneas e importes.

**Why this priority**: es lo que da nombre a 004 y lo que más diferencia al sistema nuevo del legacy,
donde el carrito se pierde al caducar la sesión. No necesita cuentas, así que se puede entregar sola.

**Independent Test**: añadir el libro 1 × 2, cerrar el navegador (borrando las cookies de sesión pero
no las duraderas), volver a abrir la tienda y comprobar «Mi carrito» con 2 unidades y 53,34 €.

**Acceptance Scenarios**:

1. **Given** un visitante con el libro 1 × 2 en su carrito, **When** cierra el navegador y vuelve a
   la tienda con el mismo navegador dentro del plazo de FR-003, **Then** ve su carrito con la misma
   línea, cantidad e importe unitario (RULE-022).
   - **Cambio intencionado:** en el legacy el carrito se pierde al caducar la sesión.
2. **Given** ese carrito, **When** se reinicia el servicio, **Then** el visitante lo sigue viendo
   igual (ya lo garantiza 003, FR-013).
3. **Given** un visitante cuyo carrito lleva más tiempo sin cambios del que fija FR-003, **When**
   vuelve a la tienda, **Then** su carrito está vacío y no ve «Mi carrito» (RULE-029).
4. **Given** dos navegadores distintos sin sesión iniciada, **When** cada uno añade un libro, **Then**
   cada uno ve solo su propio carrito (RULE-022).
5. **Given** un visitante que borra las cookies de la tienda, **When** vuelve, **Then** empieza con un
   carrito vacío; su carrito anterior no se puede recuperar y caduca según FR-003.

---

### User Story 2 - Iniciar sesión y encontrar el carrito de la cuenta (Priority: P2)

Un cliente inicia sesión con su usuario y contraseña. El carrito que tenía como visitante en ese
navegador pasa a su cuenta, combinado con el que ya tuviera guardado. Si después inicia sesión en otro
navegador, ve el mismo carrito.

**Why this priority**: es la otra mitad de P03 y la base de la historia 3 de 002 (comentar y valorar
exigen sesión, RULE-010). Necesita la historia 1 para tener algo que combinar.

**Independent Test**: como visitante, añadir el libro 2 × 1; iniciar sesión con un cliente de prueba
cuyo carrito guardado tiene el libro 1 × 2; comprobar un carrito con las dos líneas y 116,42 €. Iniciar
sesión con el mismo cliente en otro navegador y ver el mismo carrito.

**Acceptance Scenarios**:

1. **Given** un cliente de prueba sin sesión, **When** introduce su usuario y contraseña correctos,
   **Then** queda identificado, vuelve a la página desde la que pidió iniciar sesión y la tienda lo
   indica en todas las páginas, con la opción de cerrar sesión (FR-005).
2. **Given** un usuario o una contraseña incorrectos, **When** intenta iniciar sesión, **Then** ve el
   mismo mensaje en los dos casos, sin revelar si la cuenta existe, y sigue como visitante con su
   carrito intacto.
3. **Given** un visitante con el libro 2 × 1 y una cuenta cuyo carrito guardado tiene el libro 1 × 2,
   **When** inicia sesión, **Then** el carrito de la cuenta tiene las dos líneas y el total es 116,42 €,
   y el carrito de visitante deja de existir (FR-006).
4. **Given** un visitante con el libro 1 × 3 y una cuenta con el libro 1 × 2, **When** inicia sesión,
   **Then** el carrito de la cuenta tiene una sola línea del libro 1 con cantidad 5, al importe
   unitario que tenía en la cuenta, y el total es 133,35 € (FR-006).
5. **Given** un visitante con el carrito vacío y una cuenta con líneas, **When** inicia sesión,
   **Then** ve el carrito de la cuenta, sin cambios.
6. **Given** un cliente con sesión en un navegador, **When** inicia sesión en otro navegador, **Then**
   ve el mismo carrito, y los cambios que haga en uno se ven en el otro al recargar.
7. **Given** un cliente con sesión, **When** añade, cambia o quita líneas, **Then** se aplican las
   reglas de 003 sobre el carrito de su cuenta.

---

### User Story 3 - Cerrar sesión sin dejar el carrito a la vista (Priority: P3)

Un cliente cierra sesión en un navegador compartido. La siguiente persona que lo use no ve su carrito
ni ningún dato suyo; el cliente lo recupera al volver a iniciar sesión.

**Why this priority**: corrige un defecto de privacidad del legacy (RULE-022), pero solo importa una
vez existen las sesiones de la historia 2.

**Independent Test**: con sesión iniciada y el libro 1 × 2 en el carrito, cerrar sesión y comprobar
que no aparece «Mi carrito» ni el nombre del cliente; volver a iniciar sesión y ver el libro 1 × 2.

**Acceptance Scenarios**:

1. **Given** un cliente con sesión y líneas en su carrito, **When** cierra sesión, **Then** el
   navegador queda como un visitante nuevo, con el carrito vacío y sin «Mi carrito» (RULE-022).
   - **Cambio intencionado:** en el legacy, tras «Logout» el carrito sigue a la vista en ese
     navegador.
2. **Given** ese cliente, **When** vuelve a iniciar sesión en cualquier navegador, **Then** recupera
   su carrito tal como lo dejó.
3. **Given** un navegador tras cerrar sesión, **When** se usa el botón «Atrás» o una pestaña que
   seguía abierta, **Then** cualquier operación sobre el carrito del cliente se rechaza; la página
   muestra el estado de visitante.
4. **Given** un cliente con sesión, **When** pasan 30 minutos sin actividad o cierra el navegador,
   **Then** la sesión termina sola, con el mismo efecto que cerrarla; al volver, el navegador es un
   visitante y el cliente recupera su carrito al iniciar sesión de nuevo (FR-009).

---

### Edge Cases

- **Combinar por encima de los límites de 003:** si al sumar una línea pasaría de 99 unidades, o el
  carrito resultante pasaría de 50 libros distintos, se aplica FR-007 y el cliente ve un aviso de qué
  se ha ajustado.
- **Precio distinto en los dos carritos:** el mismo libro puede tener un importe unitario distinto en
  cada carrito, porque cada línea congela el precio del momento (RULE-020 de 003). La línea combinada
  conserva el importe de la cuenta (FR-006). Un libro que solo estaba en el carrito de visitante pasa
  con su propio importe unitario.
- **Iniciar sesión dos veces seguidas** (doble clic, dos pestañas): la combinación se hace una sola
  vez; las unidades no se suman dos veces.
- **Visitante sin carrito que inicia sesión:** ve el carrito de su cuenta; no se crea un carrito vacío.
- **Cuenta sin carrito y visitante con carrito:** el carrito de visitante pasa a la cuenta tal cual.
- **Iniciar sesión con otra cuenta sin cerrar la anterior:** equivale a cerrar sesión e iniciarla con
  la nueva; el carrito de la primera cuenta no pasa a la segunda.
- **Cuenta desactivada o inexistente** con una sesión abierta: la siguiente operación la trata como
  visitante.
- **Muchos intentos fallidos de inicio de sesión:** se aplica FR-011.
- **Carrito caducado con la página abierta:** la siguiente operación se hace sobre un carrito nuevo y
  vacío, y el visitante lo ve.
- **Fallo del servicio al iniciar sesión o combinar:** no se pierde ninguno de los dos carritos; el
  cliente ve un mensaje con la opción de reintentar.

## Requirements *(mandatory)*

### Functional Requirements

**Carrito de visitante (US1)**

- **FR-001**: El carrito de un visitante DEBE seguir disponible en el mismo navegador después de
  cerrarlo y volver a abrirlo, mientras no caduque (FR-003) (RULE-022).
  - **Cambio intencionado:** en el legacy el carrito vive en la sesión HTTP y se pierde con ella.
- **FR-002**: El identificador que liga el carrito al navegador del visitante DEBE ser opaco e
  imposible de adivinar, y la tienda NO DEBE guardarlo de forma que quien lea sus datos pueda
  suplantar al visitante (RULE-022; amplía FR-013 de 003).
- **FR-003**: El carrito de un visitante DEBE caducar a los 30 días sin cambios. Un carrito
  caducado deja de verse y la tienda lo elimina. El carrito de un cliente no caduca (RULE-022, P03).
  - **Cambio intencionado:** en el legacy el carrito caduca con la sesión HTTP.
  - Cualquier cambio en el carrito (añadir, cambiar una cantidad, quitar) vuelve a contar los 30 días;
    solo verlo no.
- **FR-004**: Usar el carrito DEBE seguir sin requerir cuenta (RULE-010, decidido en 003).
  - **Cambio intencionado:** en el legacy «Buy» solo se ve con sesión iniciada (O06).

**Identidad mínima (US2, US3)**

- **FR-005**: Un cliente DEBE poder iniciar sesión con su nombre de usuario y su contraseña, y cerrar
  sesión desde cualquier página. Mientras tiene sesión, la tienda muestra que está identificado
  (RULE-010: el legacy distingue al visitante del usuario con sesión).
  - Tras iniciar sesión, el cliente vuelve a la página desde la que lo pidió. Solo se vuelve a
    páginas de la propia tienda; cualquier otra dirección lleva a la portada.
  - Solo existen las cuentas de prueba creadas al instalar la tienda, explicadas en el `README.md`
    (P05). **Cambio intencionado:** el legacy permite crear cuentas («Sign Up»); el alta de cuentas
    es de Identidad, que no se moderniza.
  - Las cuentas del legacy NO se migran: sus contraseñas están guardadas en claro (O11, P05). Las
    contraseñas se guardan con un algoritmo de resumen adaptativo, nunca en claro ni de forma
    reversible.
  - Solo existen cuentas de cliente. Las acciones de administración siguen fuera de alcance, así que
    ninguna cuenta tiene permisos especiales (RULE-017 de 001, RULE-018 de 002).

**Carrito de la cuenta y combinación (US2)**

- **FR-006**: Al iniciar sesión, el carrito de visitante de ese navegador DEBE combinarse con el
  carrito guardado de la cuenta, que pasa a tener las líneas de los dos (RULE-019, RULE-020, P03). Después, el carrito de
  visitante deja de existir y el navegador usa el carrito de la cuenta.
  - Si un libro está en los dos, queda una sola línea con la suma de las cantidades y el importe
    unitario que tenía en la cuenta (como la regla de 003 de sumar a la línea existente, FR-005).
  - Las líneas que pasan del carrito de visitante van detrás de las de la cuenta, en su orden de alta.
  - **Cambio intencionado:** en el legacy no hay carrito de cuenta; el carrito sigue en la sesión
    HTTP al iniciar sesión.
- **FR-007**: El carrito combinado DEBE respetar los límites de 003 (RULE-019, RULE-020): como mucho
  99 unidades por línea y 50 libros distintos. Lo que no quepa no se añade, y el cliente ve un aviso que dice qué libros o
  unidades no se han podido pasar, en la página a la que vuelve (FR-005). Nunca se pierde una línea
  que ya estaba en el carrito de la cuenta.
- **FR-008**: Un cliente con sesión DEBE ver y modificar el mismo carrito desde cualquier navegador
  en el que inicie sesión. El carrito pertenece a la cuenta, no al navegador (RULE-022).
  - **Cambio intencionado:** en el legacy el propietario es la sesión (O09).

**Cerrar sesión y caducidad de la sesión (US3)**

- **FR-009**: Al cerrar sesión, tras 30 minutos sin actividad o al cerrar el navegador, este DEBE
  dejar de tener acceso a la cuenta y a su carrito, y quedar como un visitante nuevo con el carrito
  vacío. El carrito de la cuenta se conserva para el próximo inicio de sesión (RULE-022).
  - **Cambio intencionado:** en el legacy «Logout» no invalida la sesión y el carrito sigue a la vista.

**Seguridad**

- **FR-010**: Solo el dueño de un carrito (el navegador del visitante o la cuenta del cliente) DEBE
  poder verlo o modificarlo. Una petición sobre un carrito ajeno se rechaza sin revelar si existe
  (RULE-022, amplía FR-013 de 003).
- **FR-011**: Tras 5 intentos fallidos seguidos de inicio de sesión para una misma cuenta, la tienda
  DEBE rechazar los siguientes durante 15 minutos con el mismo mensaje genérico, aunque la contraseña
  sea correcta (sin RULE: seguridad nueva, constitución V).
- **FR-012**: Iniciar y cerrar sesión DEBEN aceptarse solo desde la propia tienda, con protección
  frente a peticiones de otros sitios (D08). Al iniciar sesión, el identificador de la sesión DEBE
  cambiar, para que nadie pueda fijarlo de antemano (sin RULE: seguridad nueva, constitución V).
- **FR-013**: Los errores de inicio de sesión y de combinación DEBEN mostrarse con un mensaje
  comprensible, sin detalles internos, y anunciarse a los lectores de pantalla. Iniciar y cerrar
  sesión se pueden hacer con el teclado, sin desplazamiento horizontal a 375, 768 y 1280 px
  (sin RULE: accesibilidad, constitución VI).

**Frontera con Pedidos**

- **FR-014**: La tienda NO DEBE ofrecer «Confirmar pedido»: Pedidos no se moderniza (P02). Por tanto,
  el carrito no se vacía por una compra (O10).
  - **Cambio intencionado:** en el legacy «Confirm» crea el pedido y borra el carrito.

### Key Entities *(include if feature involves data)*

- **Cuenta de cliente**: nombre de usuario único y resumen de la contraseña. No guarda datos
  personales más allá de los necesarios para identificarse. No se migra del legacy (P05).
- **Sesión**: une un navegador a una cuenta mientras dura. Termina al cerrarla, tras 30 minutos sin
  actividad o al cerrar el navegador (FR-009).
- **Identificador de visitante**: une un navegador sin sesión a su carrito; dura 30 días desde el
  último cambio del carrito (FR-003).
- **Carrito** (de 003): pasa a pertenecer a un visitante **o** a una cuenta, nunca a los dos. Guarda
  la fecha de su último cambio, para la caducidad.
- **Línea del carrito** (de 003): sin cambios; la combinación mueve o suma líneas según FR-006.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Un carrito de visitante con líneas se recupera intacto al volver con el mismo navegador
  después de cerrarlo, en el 100 % de los casos dentro del plazo de FR-003.
- **SC-002**: Los escenarios de combinación de la historia 2 coinciden al céntimo: 116,42 € con el
  libro 1 × 2 y el libro 2 × 1.
- **SC-003**: Tras cerrar sesión, ninguna página ni operación del navegador muestra o modifica el
  carrito de la cuenta: probado sobre todas las operaciones del carrito.
- **SC-004**: Ninguna persona puede ver ni cambiar el carrito de otra: probado con dos visitantes y
  dos clientes a la vez sobre todas las operaciones, incluida la combinación.
- **SC-005**: Un cliente inicia sesión y ve su carrito combinado en menos de 2 segundos.
- **SC-006**: Las reglas P0 de 004 (RULE-019 y RULE-022) y RULE-010 figuran en
  `docs/trazabilidad.md` con su estado y una prueba automática que las nombra.
- **SC-007**: Ninguna contraseña se puede leer en la base de datos, en los registros ni en el
  repositorio.

## Assumptions

- **Base de 003:** el carrito ya está en la tienda y pertenece a la sesión del navegador (003 FR-013,
  research R3). 004 lo amplía sin rehacer cómo se guardan las líneas ni las reglas de importes.
- **Usuarios de prueba:** el `README.md` explica con qué cuentas se prueba la tienda.
  Sus contraseñas no se toman del legacy: se configuran al instalar con una variable de entorno. El
  repositorio solo trae un valor de ejemplo en `.env.example`, como la contraseña de la base de datos
  (D17).
- **Un rol:** todas las cuentas son de cliente. El grupo «Administrators» del legacy no se usa porque
  la administración no se moderniza.
- **Sesión:** 30 minutos de inactividad es el valor habitual de los servidores de aplicaciones y el
  que usa el legacy por defecto (RULE-022: no está configurado en `web.xml`).
- **Bloqueo por intentos fallidos:** 5 intentos y 15 minutos son valores habituales; protegen contra
  la adivinación de contraseñas sin bloquear de forma permanente a nadie.
- **Comentar y valorar (002, historia 3):** usarán la sesión de esta especificación. 004 no define qué
  se puede hacer con ella en la ficha.
- **Reparto:** responsable `abcb5-ua`, revisa `aggg15` (`docs/agrupamiento.md`).
