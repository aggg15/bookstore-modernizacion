---
description: "Tareas de 004 · Carrito persistente"
---

# Tasks: Carrito persistente

**Input**: documentos de diseño de `specs/004-carrito-persistente/`: [plan.md](plan.md),
[spec.md](spec.md), [research.md](research.md), [data-model.md](data-model.md),
[contracts/sesion.openapi.yaml](contracts/sesion.openapi.yaml) y [quickstart.md](quickstart.md).

**Tests**: son obligatorias (constitución III y VI). La prueba de cada regla va **antes** de la
implementación que la satisface, en un commit `test(004)`, y lleva su `RULE-xxx` en el nombre visible.
En las pruebas, el CSRF se envía con la cookie `XSRF-TOKEN` y la cabecera `X-XSRF-TOKEN`; nunca con
`csrf()`.

Pruebas de las reglas de 004:

| Regla | Pruebas |
|---|---|
| RULE-019 (P0) | T013, T014 |
| RULE-022 (P0) | T007, T008, T015, T024 |
| RULE-010 (P0, parte de comprar sin cuenta) | T007 |
| RULE-029 | T007, T008 |

Requisitos y criterios de éxito → tareas (prueba · implementación):

| Requisito | Tareas |
|---|---|
| FR-001, FR-002 | T007, T008 · T009 |
| FR-003 | T007 · T010, T011 |
| FR-004 | T007 · — (003 ya lo cumple) |
| FR-005 | T012, T016, T017 · T018, T020, T022 |
| FR-006, FR-007 | T013, T017 · T019, T020, T023 |
| FR-008 | T015, T017 · T021 |
| FR-009 | T024, T025 · T026, T027 |
| FR-010 | T015, T024 · T021 |
| FR-011 | T012 · T018 |
| FR-012 | T012 · T018, T020 |
| FR-013 | T016, T017, T025 · T022, T023, T027 |
| FR-014 | T029 · — (no hay «Confirmar pedido») |
| SC-001 | T007, T008 |
| SC-002 | T013, T017 |
| SC-003 | T024, T025 |
| SC-004 | T015, T024 |
| SC-005 | T030 |
| SC-006 | T031 |
| SC-007 | T012 · T005 |

**Responsable**: `abcb5-ua`. **Revisor**: `aggg15`.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: se puede hacer a la vez que otras tareas [P] de la misma fase (ficheros distintos).
- **[Story]**: US1, US2 o US3.

---

## Phase 1: Setup

- [x] T001 Traer `main` a `004-carrito-persistente`, con 001, 002 y 003 integradas. Hecho en
  `55f9c76`; el conflicto de `docs/decisiones.md` se resolvió dejando D13, D14 y D15.
- [x] T002 [P] Configuración:
  - **`.env.example`, `compose.yaml` y `application.yaml`:**
    - `CUENTAS_PRUEBA` (`cliente1,…,cliente9`) y `CUENTAS_PRUEBA_CONTRASENA` (con valor de ejemplo,
      D17);
    - `SESION_COOKIE_SEGURA`;
  - **solo en `application.yaml`:** `bookstore.sesion.inactividad` (`PT30M`) y
    `bookstore.carrito.caducidad-visitante` (`P30D`).

---

## Phase 2: Foundational (bloquea las tres historias)

- [x] T003 [P] Prueba `backend/src/test/java/bookstore/comun/identidad/MigracionIdentidadIT.java`:
  - existen `usuario` y `sesion`;
  - **`RULE-019 un carrito es de un visitante o de una cuenta, no de los dos ni de ninguno`**: la
    restricción `check` rechaza los dos casos;
  - **`RULE-019 una cuenta tiene un solo carrito`**: `unique (usuario_id)`;
  - las referencias de `valoracion` y `comentario` a `usuario` (D19).
- [x] T004 `backend/src/main/resources/db/migration/V30__identidad_y_carrito_persistente.sql` según
  [data-model.md](data-model.md). Con esto pasa T003.
- [x] T005 [P] `bookstore.comun.identidad`:
  - `Cliente`, `Usuario` y `UsuarioRepositorio`;
  - `CuentasPrueba`, un `ApplicationRunner` que crea o actualiza las cuentas de `CUENTAS_PRUEBA` con
    bcrypt y no hace nada si la contraseña está vacía (R4, D17). Su prueba (SC-007) es de T012.
- [x] T006 Refactorización sin cambio de comportamiento en `bookstore.carrito`:
  - `Propietario` (`Visitante(hash)` | `Cuenta(usuarioId)`, R5);
  - `CarritoServicio` y `CarritoRepositorio` lo reciben en lugar del hash;
  - el controlador sigue usando solo la cookie.

  Las pruebas de 003 siguen en verde sin tocarlas (D13).

---

## Phase 3: User Story 1 · El carrito del visitante sigue ahí al volver (P1) 🎯 MVP

**Goal**: el carrito de visitante sobrevive a cerrar el navegador y caduca a los 30 días sin cambios.

**Independent Test**: añadir el libro 1 × 2, abrir un navegador nuevo con solo las cookies duraderas y
ver 53,34 €; con `actualizado_en` de hace 31 días, el carrito está vacío.

### Tests for User Story 1 ⚠️ (antes de T009–T011)

- [x] T007 [P] [US1] `backend/src/test/java/bookstore/carrito/PersistenciaVisitanteIT.java`:
  - `RULE-022 la cookie CARRITO dura 30 días y se renueva al cambiar el carrito` (`Max-Age=2592000`,
    `HttpOnly`, `SameSite=Lax`);
  - `RULE-022 RULE-010 tras cerrar el navegador, la misma cookie recupera el carrito sin cuenta`;
  - `FR-003 un carrito de visitante sin cambios en 30 días caduca y se borra`;
  - `FR-003 ver el carrito no renueva la caducidad; cambiarlo sí`;
  - `RULE-029 FR-003 la tarea de caducidad borra los carritos de visitante caducados y no los de cuenta`.
- [x] T008 [P] [US1] `frontend/e2e/carrito-persistente.spec.ts`:
  `test('RULE-022 el carrito del visitante sigue ahí tras cerrar el navegador')`. Añade el libro 1 × 2
  y abre un contexto nuevo solo con las cookies que tienen caducidad. Comprueba «Mi carrito (2)» y
  53,34 € (RULE-029), con axe en tres anchos.

### Implementation for User Story 1

- [x] T009 [US1] `CookieCarrito`: `Max-Age` de 30 días. `CarritoControlador` la reemite en cada
  operación que cambia el carrito (R1).
- [x] T010 [US1] Caducidad al acceder:
  - `actualizado_en = now()` en cada cambio;
  - `CarritoRepositorio` trata como inexistente y borra el carrito de visitante caducado (R2).
- [x] T011 [US1] `CaducidadCarritos`: `@Scheduled` cada hora y `@EnableScheduling`. Con esto pasan
  T007 y T008.

---

## Phase 4: User Story 2 · Iniciar sesión y encontrar el carrito de la cuenta (P2)

**Goal**: iniciar sesión con una cuenta de prueba, combinar los carritos y ver el mismo carrito en
cualquier navegador.

**Independent Test**: visitante con el libro 2 × 1; la cuenta tiene el libro 1 × 2; al iniciar sesión,
116,42 €. Mismo carrito en otro navegador con la misma cuenta.

### Tests for User Story 2 ⚠️ (antes de T018–T023)

- [x] T012 [P] [US2] `backend/src/test/java/bookstore/comun/identidad/AutenticacionIT.java`:
  - `FR-005 con usuario y contraseña correctos se inicia sesión`;
  - `FR-005 usuario inexistente y contraseña incorrecta dan el mismo 401`;
  - `FR-011 tras 5 fallos la cuenta se bloquea 15 minutos, aunque la contraseña sea correcta`;
  - `FR-012 cada inicio de sesión emite un token nuevo y la base de datos solo guarda su hash`;
  - `FR-012 sin token CSRF no se inicia ni se cierra sesión`;
  - `SC-007 las contraseñas de las cuentas de prueba se guardan con bcrypt y nunca en claro`.
- [x] T013 [P] [US2] `backend/src/test/java/bookstore/carrito/CombinacionCarritosIT.java`:
  - `RULE-019 al iniciar sesión el carrito de visitante se combina con el de la cuenta (116,42 €)`;
  - `RULE-019 el mismo libro en los dos suma las cantidades con el importe de la cuenta (133,35 €)`;
  - `RULE-019 sin carrito de visitante se ve el de la cuenta sin cambios`;
  - `RULE-019 sin carrito de cuenta, el de visitante pasa tal cual`;
  - `FR-007 por encima de 99 unidades o 50 libros se avisa y no se pierde nada de la cuenta`;
  - `RULE-019 después de combinar, el carrito de visitante ya no existe`.
- [x] T014 [P] [US2] `backend/src/test/java/bookstore/carrito/ConcurrenciaSesionIT.java`:
  `RULE-019 dos inicios de sesión a la vez combinan una sola vez`.
- [x] T015 [P] [US2] `backend/src/test/java/bookstore/carrito/SesionCarritoIT.java`:
  - `RULE-022 FR-008 un cliente ve y cambia el mismo carrito desde dos navegadores`;
  - `RULE-022 FR-010 un cliente no ve el carrito de otra cuenta ni el de visitante de su navegador`.
- [x] T016 [P] [US2] `ContratoSesionIT`: `obtenerSesion`, `iniciarSesion` y `cerrarSesion` en
  `/v3/api-docs`. Vitest de `lib/sesion.ts` y de `FormularioSesion`:
  - etiquetas;
  - error con `role="alert"`;
  - botón desactivado mientras espera;
  - `volver` solo a rutas de la tienda.
- [x] T017 [P] [US2] En `carrito-persistente.spec.ts`,
  `test('RULE-019 iniciar sesión combina el carrito y vuelve a la página')`. Usa una cuenta por ancho.
  Se vacía la cuenta, se añade el libro 1 × 2 como visitante en un contexto y se inicia sesión. En otro
  contexto se añade el libro 2 × 1 y se inicia sesión con la misma cuenta. Comprueba 116,42 €, «Hola,
  clienteN», la vuelta a la ficha y axe en `/iniciar-sesion`.

### Implementation for User Story 2

- [x] T018 [US2] `Autenticacion`, `Sesiones`, `CookieSesion` y `FiltroSesion` en
  `bookstore.comun.identidad` (R3, R4):
  - bcrypt, mensaje único, bloqueo y token nuevo;
  - inactividad de 30 minutos.

  `ConfiguracionSeguridad` añade el filtro y abre `/api/sesion`.
- [x] T019 [US2] `CombinacionCarritos` (R6): orden de bloqueo cuenta → visitante, límites y avisos.
- [x] T020 [US2] `SesionControlador`: `GET` y `POST /api/sesion` según el contrato. Al iniciar sesión,
  combina, crea la sesión y caduca la cookie `CARRITO`.
- [x] T021 [US2] `CarritoControlador`: con un `Cliente` en el contexto, el propietario es la cuenta
  (R5). Con esto pasan T012–T015.
- [x] T022 [US2] `frontend/src/lib/sesion.ts` y `app/iniciar-sesion/page.tsx` con `FormularioSesion`:
  - `noindex`;
  - `volver` validado;
  - los avisos van a `sessionStorage`;
  - se emite `carrito-cambiado`.
- [x] T023 [US2] `EstadoSesion` en `Cabecera.tsx` («Iniciar sesión» o «Hola, …») y `AvisosSesion` en
  el layout. Con esto pasan T016 y T017.

---

## Phase 5: User Story 3 · Cerrar sesión sin dejar el carrito a la vista (P3)

**Goal**: tras cerrar sesión, o tras 30 minutos sin actividad, el navegador es un visitante nuevo; la
cuenta conserva su carrito.

**Independent Test**: con sesión y el libro 1 × 2, cerrar sesión. No hay «Mi carrito» ni «Hola». Al
volver a iniciar sesión, el libro 1 × 2 sigue ahí.

### Tests for User Story 3 ⚠️ (antes de T026–T027)

- [x] T024 [P] [US3] En `SesionCarritoIT`:
  - `RULE-022 al cerrar sesión el navegador queda como un visitante nuevo y la cuenta conserva su
    carrito`;
  - `RULE-022 tras cerrar sesión, una operación sobre una línea de la cuenta da 404 y no cambia nada`;
  - `FR-009 30 minutos sin actividad cierran la sesión`;
  - `RULE-022 iniciar sesión con otra cuenta no le pasa el carrito de la primera`;
  - `RULE-022 si la cuenta ya no existe, la sesión pasa a visitante` (analyze C1).
- [x] T025 [P] [US3] En `carrito-persistente.spec.ts`,
  `test('RULE-022 cerrar sesión no deja el carrito a la vista')`, con el teclado y axe.

### Implementation for User Story 3

- [x] T026 [US3] `DELETE /api/sesion` en `SesionControlador`: borra la sesión y caduca `SESION` y
  `CARRITO` (R7). Iniciar sesión cierra antes la sesión anterior del navegador.
- [x] T027 [US3] Botón «Cerrar sesión» en `EstadoSesion`. Emite `carrito-cambiado` con un carrito
  vacío y refresca la página. Con esto pasan T024 y T025.

---

## Phase 6: Polish & Cross-Cutting Concerns

- [x] T028 [P] `ModulosTest` y `ContratoOpenApiIT` en verde con `comun.identidad`. `README.md`: las
  cuentas de prueba y las variables nuevas los lleva F6 (#10).
- [x] T029 [P] FR-014: comprobar que no hay ninguna operación de pedido en `/v3/api-docs` ni en la
  interfaz. Se anota en la evidencia.
- [x] T030 Ejecutar [quickstart.md](quickstart.md) contra una pila desechable. Medir que iniciar sesión
  tarda menos de 2 s (SC-005) y guardar la salida en `docs/evidencias/004-quickstart.txt`.
- [x] T031 `docs/trazabilidad.md`:
  - filas de 004 para RULE-019 y RULE-022, con los nombres reales de las pruebas;
  - RULE-029, como apoyo;
  - la fila 004 del resumen de cobertura P0.
- [x] T032 `docs/evidencias/004-pruebas.txt` con la salida real de `./mvnw verify`, `npm test`, lint,
  `typecheck` y Playwright.
- [x] T033 (#30) Abrir la PR de 004 hacia `main` con la plantilla y pedir la revisión de `aggg15`. Al
  integrarla: etiqueta `004-implementada` y cerrar #5.

---

## Dependencies & Execution Order

- **Setup y Foundational (T001–T006):** antes de todo. T004 depende de T003; T005 y T006 dependen de
  T004.
- **US1 (T007–T011):** solo necesita la fase 2. Es el MVP.
- **US2 (T012–T023):** necesita la fase 2. Las pruebas T012–T017 van antes que T018–T023.
- **US3 (T024–T027):** necesita T018 y T020 (sesión e inicio de sesión).
- **Polish (T028–T033):** al final.

### Parallel Opportunities

- T003 y T005 (ficheros distintos), y después T006.
- Las pruebas de cada historia ([P]) se escriben a la vez.
- El backend (T018–T021) y el frontend (T022–T023) de la US2 se pueden hacer a la vez a partir del
  contrato.

## Implementation Strategy

1. Fase 2 y US1: el carrito de visitante ya dura y caduca. Se puede validar solo (MVP).
2. US2: iniciar sesión y combinar.
3. US3: cerrar sesión.
4. Pulido, evidencias, trazabilidad y PR.
