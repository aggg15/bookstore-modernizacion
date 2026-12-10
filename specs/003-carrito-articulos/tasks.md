---
description: "Tareas de 003 · Carrito: artículos e importes"
---

# Tasks: Carrito · artículos e importes

**Input**: documentos de diseño de `specs/003-carrito-articulos/`: [plan.md](plan.md), [spec.md](spec.md),
[research.md](research.md), [data-model.md](data-model.md),
[contracts/carrito.openapi.yaml](contracts/carrito.openapi.yaml) y [quickstart.md](quickstart.md).

**Tests**: son obligatorias (constitución III y VI). La prueba de cada regla va **antes** de la
implementación que la satisface y lleva su `RULE-xxx` en el nombre visible
(`@DisplayName("RULE-021 …")` / `test('RULE-029 …')`).

Pruebas de las P0 de 003:

| Regla | Pruebas |
|---|---|
| RULE-004 | T003, T014 |
| RULE-005 | T003, T014, T033 |
| RULE-009 | T014 |
| RULE-010 | T014 |
| RULE-019 | T014, T015 |
| RULE-020 | T014 |
| RULE-021 | T015, T026, T027 |
| RULE-022 | T016 |
| RULE-026 | T003 |

Requisitos y criterios de éxito → tareas (prueba · implementación):

| Requisito | Tareas |
|---|---|
| FR-001 | T018, T042 · T024 |
| FR-002 | T014, T015 · T010, T020 |
| FR-003 | T006, T014, T026 · T007, T021 |
| FR-004 | T005, T014 · T008, T020 |
| FR-005 | T006, T014 · T007, T020 |
| FR-006, FR-007 | T003, T004, T014, T018 · T009 |
| FR-008 | T003, T017 · T009, T019, T025 |
| FR-009 | T014 · T010, T025 |
| FR-010 | T015, T026, T027 · T028, T030 |
| FR-011, FR-012 | T026, T027 · T028–T030 |
| FR-013, FR-014 | T016 · T011, T022 |
| FR-015 | T014, T016, T026 · T012, T020, T028 |
| FR-016 | T014 · T020 |
| FR-017 | T031, T032 · T009, T034 |
| FR-018 | T018, T027, T032, T033 · T025, T030, T034 |
| SC-001 | T004 |
| SC-002 | T036 |
| SC-003 | T014, T026 |
| SC-004 | T016, T036 |
| SC-005 | T037 |
| SC-006 | T027, T033 |

**Responsables**: según [reparto.md](reparto.md) (propuesta pendiente de confirmar en #4).
- `aggg15` hace el backend y la documentación (pista A).
- `abcb5-ua` hace la interfaz (pista B, rama `003-frontend-carrito`), coloca el componente en la ficha
  (T042) e integra la PR final (T043). Contrato en TypeScript, errores, textos y recorridos:
  [guia-interfaz.md](guia-interfaz.md).
- Cada uno revisa lo del otro.

**Organization**: por historia de usuario.

- US1 (P1): añadir y ver importes.
- US2 (P2): cambiar cantidades y quitar.
- US3 (P3): indicador «Mi carrito» y carrito vacío.

## Format: `[ID] [P?] [Story] Description`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- **[Story]**: historia a la que pertenece (US1–US3).
- Rutas: `backend/src/main/java/bookstore/…`, `backend/src/test/java/bookstore/…`,
  `backend/src/main/resources/…` y `frontend/src/…`.

---

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: partir del código de 001 y declarar el módulo.

- [x] T001 (aggg15) Integrar `main`, ya con 001 (#20), en la rama `003-carrito-articulos` (R1).
  Comprobar que `./mvnw verify` y `npm test` siguen en verde. Si #20 no está integrada todavía,
  integrar `001-catalogo-navegacion` y anotarlo en la PR.
- [x] T002 (aggg15) Crear `backend/src/main/java/bookstore/carrito/package-info.java`:
  - `@ApplicationModule(displayName = "Carrito", allowedDependencies = {"catalogo :: api", "comun"})`;
  - así `ModulosTest` falla si `carrito` usa algo del catálogo que no sea su API publicada (R2).

---

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: esquema, consulta del catálogo, cálculo de importes, cookie y errores. Ninguna historia
empieza sin esta fase.

### Pruebas (antes de la implementación)

- [x] T003 [P] (aggg15) Prueba `backend/src/test/java/bookstore/carrito/CalculadoraImportesCarritoTest.java`:
  - `@DisplayName("RULE-004 importe de línea = importe unitario × cantidad")`: 26.67 × 2 = `53.34`;
    55.15 × 2 = `110.30` (D06, Cambio intencionado frente a 110.31);
  - `@DisplayName("RULE-005 total = suma de las líneas; vacío = 0.00")`: 53.34 + 63.08 = `116.42`;
    sin líneas, `0.00`;
  - `@DisplayName("RULE-026 importes con escala 2")`: todos los resultados con `scale() == 2`.
- [x] T004 [P] (aggg15) Prueba `backend/src/test/java/bookstore/carrito/ImportesPropiedadesTest.java`
  con `@DisplayName("SC-001 en 100 carritos al azar el total es la suma exacta de las líneas")`:
  - semilla fija;
  - precios de venta reales de los 60 libros, copiados de la semilla como constantes de la prueba;
  - entre 1 y 50 líneas, con cantidades de 1 a 99.
- [x] T005 [P] (aggg15) Prueba `backend/src/test/java/bookstore/catalogo/ConsultasCatalogoIT.java` con
  `@DisplayName("RULE-001 el catálogo da al carrito el precio de venta redondeado")`:
  - `libroParaCarrito(1)` → título del libro 1, `/imagenes/libros/1-mini.jpg`, `26.67`;
  - `libroParaCarrito(11)` → `55.15`;
  - `libroParaCarrito(999)` → vacío.
- [x] T006 [P] (aggg15) Prueba `backend/src/test/java/bookstore/carrito/MigracionCarritoIT.java` con
  `@DisplayName("FR-003 FR-005 el esquema impide cantidades fuera de 1–99 y dos líneas del mismo libro")`.
  Con inserciones directas, cada una en su propia prueba (una sentencia fallida por transacción), son
  rechazadas:
  - una cantidad de 0 o de 100;
  - una segunda línea del libro 1 en el mismo carrito;
  - un segundo carrito con el mismo `propietario_hash`;
  - un importe unitario negativo.

### Implementación

- [x] T007 (aggg15) Escribir `backend/src/main/resources/db/migration/V20__carrito_esquema.sql` según
  [data-model.md](data-model.md).
  - `carrito(id bigint identity PK, propietario_hash char(64) NOT NULL UNIQUE, creado_en timestamptz
    NOT NULL DEFAULT now())`.
  - `linea_carrito`:
    - `id bigint identity PK`;
    - `carrito_id bigint NOT NULL FK carrito ON DELETE CASCADE`;
    - `libro_id bigint NOT NULL FK libro`;
    - `titulo varchar(255) NOT NULL` y `miniatura varchar(255) NULL`;
    - `importe_unitario numeric(10,2) NOT NULL CHECK (importe_unitario >= 0)`;
    - `cantidad integer NOT NULL CHECK (cantidad BETWEEN 1 AND 99)`;
    - `creada_en timestamptz NOT NULL DEFAULT now()`;
    - `UNIQUE (carrito_id, libro_id)` e índice sobre `carrito_id`.

  Con esto pasa T006.
- [x] T008 (aggg15) Añadir a `backend/src/main/java/bookstore/catalogo/api/` el record `LibroParaCarrito(long
  id, String titulo, String miniatura, BigDecimal precioVenta)` y la interfaz `CatalogoConsultas`
  (`Optional<LibroParaCarrito> libroParaCarrito(long id)`).
  - La implementa `backend/src/main/java/bookstore/catalogo/libros/ConsultasCatalogo.java`, de solo
    lectura, con `CalculadoraPrecios`.
  - Con esto pasa T005.
- [x] T009 (aggg15) Escribir `backend/src/main/java/bookstore/carrito/CalculadoraImportesCarrito.java`:
  - `importeLinea(unitario, cantidad)`;
  - `total(lineas)`, con `0.00` si no hay líneas;
  - `unidades(lineas)`;
  - `BigDecimal` con la escala de `CalculadoraPrecios.ESCALA`.

  Con esto pasan T003 y T004.
- [x] T010 (aggg15) Entidades y repositorio en `backend/src/main/java/bookstore/carrito/`:
  - `Carrito` y `LineaCarrito` (líneas por `id` ascendente, FR-009);
  - `CarritoRepositorio` con:
    - `crearSiNoExiste(hash)` (`insert … on conflict (propietario_hash) do nothing`);
    - `bloquear(hash)` (`select … for update`, R4);
    - `buscarPorHash(hash)`.
- [x] T011 (aggg15) Escribir `backend/src/main/java/bookstore/carrito/CookieCarrito.java` (R3):
  - genera el token de 256 bits en base64url con `SecureRandom`;
  - calcula su SHA-256 en hexadecimal;
  - lee la cookie `CARRITO` de la petición y la escribe sin `Max-Age`, con `HttpOnly`,
    `SameSite=Lax` y `Path=/api`;
  - `Secure` según la propiedad `bookstore.carrito.cookie-segura`, que viene de
    `CARRITO_COOKIE_SEGURA` (por defecto `false`; añadirla a `application.yaml` y a `.env.example`).
- [x] T012 (aggg15) Ampliar `backend/src/main/java/bookstore/comun/errores/`:
  - `Conflicto` (409, con `title` y `detail` propios);
  - en `ManejadorErrores`, un cuerpo JSON mal formado o una cantidad que no es entera (`"abc"`,
    `1.5`) → 400 «Parámetros no válidos» con `errores[{campo, mensaje}]`, sin detalles del parser.

**Checkpoint**: `./mvnw verify` en verde con T003–T006 y `ModulosTest`.

---

## Phase 3: User Story 1 - Añadir un libro al carrito y ver su importe (Priority: P1) 🎯 MVP

**Goal**: añadir desde la ficha, con cantidad, y ver las líneas con importes y total.

**Independent Test**: con un carrito vacío, `POST /api/carrito/lineas {libroId: 1, cantidad: 2}` → una
línea de `26.67 × 2 = 53.34`, total `53.34`. En `/carrito` se ve lo mismo.

### Tests for User Story 1

- [x] T013 [P] [US1] (aggg15) Base de pruebas `backend/src/test/java/bookstore/carrito/ApiCarritoIT.java`
  (MockMvc y Testcontainers), con ayudas para pedir con una cookie `CARRITO` dada y con CSRF.
- [x] T014 [P] [US1] (aggg15) Prueba `backend/src/test/java/bookstore/carrito/AnadirAlCarritoIT.java`:
  - `@DisplayName("RULE-019 el carrito se crea con el primer libro y se reutiliza")`: `GET` sin
    cookie → vacío y `Set-Cookie: CARRITO`, sin fila en `carrito`. El primer `POST` crea un carrito;
    el segundo `POST` lo reutiliza;
  - `@DisplayName("RULE-004 RULE-005 importes de los escenarios de la US1")`: libro 1 × 2 → `53.34`;
    + libro 2 × 1 → total `116.42`; libro 11 × 2 → `110.30` (D06);
  - `@DisplayName("RULE-020 el importe unitario queda congelado")`: tras `update libro set descuento
    = 50 where id = 1`, la línea conserva `26.67`; una línea nueva del libro 6 entra al precio nuevo;
  - `@DisplayName("FR-005 añadir un libro que ya está suma la cantidad a su línea")`: libro 1 × 2 y
    luego × 3 → una línea con 5 a `26.67`. Con 98, añadir 2 → 409 «Cantidad máxima alcanzada» y la
    línea sigue en 98;
  - `@DisplayName("RULE-009 la cantidad debe ser un entero entre 1 y 99")`: 0, −3, 100, sin cantidad,
    `"abc"` y `1.5` → 400 con `errores[0].campo = "cantidad"`. El carrito no cambia;
  - `@DisplayName("RULE-010 un visitante sin cuenta puede añadir")`: sin autenticación, con CSRF → 200;
  - `@DisplayName("RULE-031 FR-009 las líneas salen en orden de alta")`: libros 5, 1 y 3 → líneas en
    ese orden, también tras sumar cantidad a la línea del libro 1;
  - libro 999 → 404 «Libro no encontrado» y no se crea el carrito;
  - `@DisplayName("FR-016 como mucho 50 libros distintos")`: con 50 líneas (libros 1–50), el libro
    51 → 409 «Carrito lleno».
- [x] T015 [P] [US1] (aggg15) Prueba `backend/src/test/java/bookstore/carrito/CarritoConcurrenciaIT.java`
  (`webEnvironment = RANDOM_PORT`, peticiones HTTP reales en paralelo y sin `@Transactional`):
  - `@DisplayName("RULE-019 diez altas simultáneas con la misma cookie crean un solo carrito")`: 10
    `POST` del libro 1 × 1 → 1 carrito, 1 línea, cantidad 10;
  - `@DisplayName("RULE-021 dos «+» simultáneos suman 2 a la cantidad guardada")`.
- [x] T016 [P] [US1] (aggg15) Prueba `backend/src/test/java/bookstore/carrito/AislamientoCarritoIT.java`:
  - `@DisplayName("RULE-022 un visitante no ve ni cambia el carrito de otro")`: con las cookies A y
    B, `GET` con B no ve las líneas de A, y `incremento`, `decremento`, `cantidad` y `DELETE` con B
    sobre una línea de A → 404 sin cambios;
  - `@DisplayName("RULE-022 el carrito se recupera tras vaciar la caché de datos")`: tras
    `EntityManager.clear()`, la misma cookie ve el mismo carrito (FR-013, SC-004);
  - `@DisplayName("FR-014 sin token CSRF no se modifica nada")`: las 4 operaciones que modifican →
    403;
  - la cookie lleva `HttpOnly`, `SameSite=Lax`, `Path=/api` y no lleva `Max-Age`; las respuestas
    llevan `Cache-Control: no-store`;
  - `CatalogoSoloLecturaIT` de 001 sigue pasando.
- [x] T017 [P] [US1] (aggg15) Prueba `backend/src/test/java/bookstore/carrito/ContratoCarritoIT.java`:
  `/v3/api-docs` expone las 6 operaciones de [contracts/carrito.openapi.yaml](contracts/carrito.openapi.yaml)
  con sus `operationId`.
- [x] T018 [P] [US1] (abcb5-ua) Pruebas de frontend.
  - `frontend/src/components/carrito/AnadirAlCarrito.test.tsx` (Vitest): el campo empieza en 1,
    admite de 1 a 99, el botón se desactiva mientras espera, la confirmación tiene `role="status"` y
    enlaza a «Mi carrito», y un 409 o 400 muestra el `title` del problema.
  - `frontend/e2e/carrito.spec.ts`: `test('RULE-004 RULE-005 el carrito muestra líneas y total')`.
    Añade los libros 1 × 2 y 2 × 1 con `page.request` (y CSRF), abre `/carrito` y comprueba 26,67 €,
    53,34 € y 116,42 €, con axe en 375, 768 y 1280 px. Se omite si no hay `E2E_BASE_URL` (R10).

### Implementation for User Story 1

- [x] T019 [P] [US1] (aggg15) Objetos del contrato en `backend/src/main/java/bookstore/carrito/api/`:
  - `CarritoVista(lineas, unidades, total, moneda, limites)`;
  - `LineaVista(id, libroId, titulo, miniatura, importeUnitario, cantidad, importeLinea)`;
  - los importes, como cadenas de dos decimales.
- [x] T020 [US1] (aggg15) `backend/src/main/java/bookstore/carrito/CarritoServicio.java`:
  - `obtener(hash)`: vacío si no hay carrito;
  - `anadir(hash, libroId, cantidad)`:
    - crear el carrito si no existe y bloquearlo;
    - pedir el libro a `CatalogoConsultas` (404 si no existe);
    - sumar a la línea existente (409 si pasa de 99) o crear la línea con el precio actual (409 si ya
      hay 50 líneas).
- [x] T021 [US1] (aggg15) `backend/src/main/java/bookstore/carrito/CarritoControlador.java`:
  - `GET /api/carrito` (`obtenerCarrito`), que emite la cookie si falta;
  - `POST /api/carrito/lineas` (`anadirAlCarrito`), con `@Valid` y `@Min(1) @Max(99)` sobre la
    cantidad y mensajes en español;
  - `Cache-Control: no-store` en todas las respuestas.
- [x] T022 [US1] (aggg15) En `backend/src/main/java/bookstore/comun/seguridad/ConfiguracionSeguridad.java`,
  permitir sin cuenta solo las 6 operaciones del carrito (R7) y mantener `denyAll` para el resto. Con
  esto pasan T014–T017.
- [x] T023 [P] [US1] (abcb5-ua) `frontend/src/lib/carrito.ts`:
  - tipos del contrato;
  - `obtenerCarrito`, `anadirAlCarrito`, `incrementar`, `decrementar`, `cambiarCantidad` y `quitar`
    con `pedirApi`, siempre desde el navegador;
  - un evento `carrito-cambiado` en `window` tras cada cambio.
- [x] T024 [US1] (abcb5-ua) `frontend/src/components/carrito/AnadirAlCarrito.tsx` (componente de cliente,
  FR-001, clarify Q2):
  - campo numérico con etiqueta, `min=1`, `max=99` y valor inicial 1;
  - botón «Añadir al carrito»;
  - confirmación «Añadido: N × título», con enlace a `/carrito`.

  Con esto pasa T018 (Vitest).
- [x] T025 [US1] (abcb5-ua) Página `frontend/src/app/carrito/page.tsx` con `TablaCarrito.tsx`,
  `LineaCarrito.tsx` y `ResumenCarrito.tsx` en `frontend/src/components/carrito/`:
  - tabla con `caption`, en orden de alta, con la miniatura y el título enlazado a la ficha;
  - importe unitario, cantidad, importe de línea y total, formateados con `lib/formato.ts`;
  - estados de carga y de error con «Reintentar»;
  - `robots: noindex`.

  Con esto pasa el e2e de T018.

**Checkpoint**: la US1 funciona por API y en `/carrito`. Es el MVP de 003.

---

## Phase 4: User Story 2 - Cambiar cantidades y quitar artículos (Priority: P2)

**Goal**: «+», «−», escribir la cantidad y quitar, siempre sobre la cantidad guardada.

**Independent Test**: con el libro 1 en cantidad 3, `incremento` → 4 y `106.68`; dos `decremento` → 2
y `53.34`.

### Tests for User Story 2

- [x] T026 [P] [US2] (aggg15) Prueba `backend/src/test/java/bookstore/carrito/CantidadesIT.java`:
  - `@DisplayName("RULE-021 «+» suma 1 y «−» resta 1 a la cantidad guardada")`: 3 → 4 → 3;
  - `@DisplayName("RULE-021 «−» en 1 quita la línea")`: el carrito sigue existiendo y, si queda vacío,
    su total es `0.00`;
  - `@DisplayName("RULE-021 «+» en 99 se rechaza")`: 409 y la cantidad sigue en 99;
  - `@DisplayName("FR-011 escribir la cantidad")`: `PUT` con 5 → 5; con 0, 100 o `"abc"` → 400 y sin
    cambios;
  - `@DisplayName("FR-012 quitar una línea")`: `DELETE` → desaparece y el total se recalcula;
  - una línea ya quitada (`DELETE` dos veces, o «+» tras quitarla) → 404 «La línea ya no está en el
    carrito».
- [x] T027 [P] [US2] (abcb5-ua) En `frontend/e2e/carrito.spec.ts`, `test('RULE-021 «+», «−», escribir y
  quitar')`:
  - con el teclado: «+», «−», escribir 5 y confirmar, y «Quitar»;
  - importes y total actualizados, con el anuncio en la región `aria-live`;
  - axe en tres anchos.

### Implementation for User Story 2

- [x] T028 [US2] (aggg15) En `CarritoServicio`, añadir `incrementar`, `decrementar`, `cambiarCantidad`
  y `quitar`. Todas bloquean el carrito y buscan la línea **dentro** del carrito del propietario (404 si
  no está, R4 y R6). Con esto pasan T026 y el segundo caso de T015.
- [x] T029 [US2] (aggg15) En `CarritoControlador`, añadir:
  - `POST …/lineas/{lineaId}/incremento` (`incrementarLinea`);
  - `POST …/decremento` (`decrementarLinea`);
  - `PUT …/cantidad` (`cambiarCantidad`);
  - `DELETE …/lineas/{lineaId}` (`quitarLinea`).
- [x] T030 [US2] (abcb5-ua) En `LineaCarrito.tsx`:
  - botones «−» y «+» con nombre accesible («Quitar una unidad de …» / «Añadir una unidad de …»);
  - campo de cantidad (1–99) que se confirma con Intro o al salir;
  - botón «Quitar»;
  - región `aria-live="polite"` con el total.

  Tras cada operación se pinta el carrito devuelto, no uno calculado en el navegador. Con esto pasa
  T027.

---

## Phase 5: User Story 3 - Saber si hay algo en el carrito y verlo vacío (Priority: P3)

**Goal**: indicador «Mi carrito» con unidades solo si hay líneas; carrito vacío con 0,00 €.

**Independent Test**: sin líneas no aparece «Mi carrito». Con 1 × 2 y 2 × 1 aparece con 3. Al
vaciarlo desaparece, y `/carrito` dice «Tu carrito está vacío» con total 0,00 €.

### Tests for User Story 3

- [x] T031 [P] [US3] (aggg15) En `AnadirAlCarritoIT`, `@DisplayName("RULE-029 unidades = suma de las
  cantidades")`: 1 × 2 y 2 × 1 → `unidades = 3`; vacío → `0`.
- [x] T032 [P] [US3] (abcb5-ua) En `frontend/e2e/carrito.spec.ts`, `test('RULE-029 «Mi carrito» solo con
  líneas y con las unidades')`: sin líneas no está en la cabecera; tras añadir, aparece «Mi carrito
  (3)» en la portada y en `/categorias/9`; tras vaciar, desaparece.
- [x] T033 [P] [US3] (abcb5-ua) En `frontend/e2e/carrito.spec.ts`, `test('RULE-005 carrito vacío con total
  0,00 €')`, con axe.

### Implementation for User Story 3

- [x] T034 [US3] (abcb5-ua) `frontend/src/components/carrito/IndicadorCarrito.tsx` (componente de cliente):
  - pide `GET /api/carrito` al montarse, lo que además emite la cookie (R4);
  - se actualiza con el evento `carrito-cambiado`;
  - solo se muestra con unidades > 0;
  - su nombre accesible es «Mi carrito, N artículos».

  En `frontend/src/components/maqueta/Cabecera.tsx`, sustituir el enlace fijo «Mi carrito» por este
  componente. Con esto pasa T032.
- [x] T035 [US3] (abcb5-ua) Estado vacío en `/carrito`: «Tu carrito está vacío», total 0,00 € y enlace al
  catálogo. Con esto pasa T033.

---

## Phase 6: Polish & Cross-Cutting Concerns

- [x] T036 (aggg15) Ejecutar [quickstart.md](quickstart.md) contra la pila, incluido el reinicio del
  backend (§4, SC-004), y medir que cada operación responde en menos de 1 s (SC-002). Guardar la
  salida en `docs/evidencias/003-quickstart.txt`.
- [x] T037 (aggg15) Rellenar las filas de 003 en `docs/trazabilidad.md`:
  - las P0 RULE-004, 005, 009, 010, 019, 020, 021, 022 y 026, con el nombre real de cada prueba y su
    estado (Conservada o Cambio intencionado, según `spec.md`);
  - además, RULE-029 y RULE-031;
  - la fila 003 del resumen de cobertura P0.
- [ ] T038 (aggg15, con la parte de interfaz de abcb5-ua) Apartados de 003 (parte de backend hecha; falta la interfaz) en `docs/memoria.md`: §3.3 (diseño y frontera con 004), §4.3
  (ciclo Spec Kit con sus commits) y §5.3 (pruebas y comparación con el legacy: 116,42 €; 110,31 € →
  110,30 €; las líneas que antes se duplicaban; 0 y −3).
- [x] T039 (aggg15) Cuando `abcb5-ua` confirme la frontera en #4 y 001 esté en `main`, registrar D13 en
  `docs/decisiones.md`: carrito guardado ligado a una cookie de sesión; 004 lo hace duradero, lo asocia
  al usuario, lo caduca y lo combina (R3).
- [x] T040 (aggg15) Pasar `/speckit-analyze` y guardar el informe en
  `specs/003-carrito-articulos/analysis/`. Sin hallazgos CRITICAL abiertos.
- [x] T041 (aggg15) Abrir la PR de 003 hacia `main` con la plantilla (#24), cuando la PR de
  `003-frontend-carrito` esté integrada en la rama de 003.
- [ ] T042 (abcb5-ua) Colocar `AnadirAlCarrito` en la ficha de 002 (su FR-011), con `libroId` del libro
  mostrado. Añadir a su recorrido de la ficha `test('RULE-019 añadir desde la ficha')`. Depende de T024
  y de que 002 esté integrada.
- [ ] T043 (abcb5-ua) Revisar y aprobar la PR de 003, integrarla con merge commit y poner la etiqueta
  `003-implementada` (D09).

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (1):** T001 va primero (necesita 001), después T002.
- **Foundational (2):** depende de la fase 1. Las pruebas T003–T006 van antes que T007–T012.
  - T006 → T007;
  - T005 → T008;
  - T003 y T004 → T009.
- **US1 (3):** depende de la fase 2. Las pruebas T013–T018 van antes que T019–T025.
  - T022 (seguridad) cierra T014–T017;
  - T023 → T024 → T025.
- **US2 (4):** depende de T020 y T021 (servicio y controlador base), y T026–T027 van antes que
  T028–T030. Se puede hacer en paralelo con la US3.
- **US3 (5):** depende de T023 y T025. T031–T033 van antes que T034–T035.
- **Pulido (6):**
  - T036 necesita la pila;
  - T040 va antes de T041;
  - T042 depende de T024 y de 002;
  - T043 va al final.

### Parallel Opportunities

- Fase 2: T003, T004, T005 y T006 a la vez. T008 y T009 a la vez tras sus pruebas.
- US1: T013–T018 a la vez. T019 y T023 en paralelo con el servicio.
- Backend (T026, T028 y T029) y frontend (T027, T030 y T034) en paralelo a partir de la US2.

### Parallel Example: User Story 1

```bash
# Pruebas de la US1 a la vez (ficheros distintos):
T014 AnadirAlCarritoIT · T015 CarritoConcurrenciaIT · T016 AislamientoCarritoIT · T017 ContratoCarritoIT · T018 frontend
# Después:
T019 (DTO) y T023 (lib/carrito.ts) → T020 (servicio) → T021 (controlador) → T022 (seguridad) → T024, T025 (interfaz)
```

---

## Implementation Strategy

### MVP (US1)

1. T001–T012: base de 001, esquema, consulta del catálogo e importes. Las pruebas fallan primero.
2. T013–T025: añadir y ver. Validar con el escenario independiente y con el e2e contra la pila.
3. Avisar a `abcb5-ua` de que `AnadirAlCarrito` existe (T042 puede empezar si 002 está lista).

### Incremental Delivery

Después vienen la US2 (T026–T030), la US3 (T031–T035), la validación (T036) y la documentación
(T037–T041).

### Commits

Commits pequeños que citan la tarea, por ejemplo `feat(003): calcular el total del carrito (T009)`. Sin
líneas de atribución a herramientas de IA. Cada tarea terminada se marca `[x]` en este fichero.
