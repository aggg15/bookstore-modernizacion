# Tareas: Catálogo · Ficha de libro

**Entrada**: [plan.md](plan.md), [spec.md](spec.md), [research.md](research.md),
[data-model.md](data-model.md), [contracts/](contracts/ficha-libro.openapi.yaml)

**Pruebas**: obligatorias por la constitución (principio III). La prueba de cada regla P0 va **antes**
de la tarea que la satisface y lleva `RULE-xxx` en su nombre visible.

## Formato: `[ID] [P?] [Historia] Descripción`

- **[P]**: se puede hacer en paralelo (ficheros distintos, sin dependencias pendientes).
- Paquete base `bookstore` (plan de 001). Rutas relativas a la raíz del repositorio.

---

## Fase 1: Preparación

- [x] T001 Comprobar que `001-catalogo-navegacion` deja en `backend/` y `frontend/` el esqueleto,
  Spring Security, el tratamiento de errores (`problem+json`) y la migración V1–V9 con libro, autor,
  libro_autor, comentario y reseña (D07), y `CalculadoraPrecios` en `bookstore.catalogo.precio`
- [x] T002 Rebasar `002-catalogo-ficha-libro` sobre `main` tras integrar #15 (2026-12-10); cuando se
  integró 001 (#20) se fusionó `main` en la rama, para no reescribir la etiqueta `002-clarify`

## Fase 2: Base (bloquea las historias)

- [x] T003 [P] Prueba `RestriccionesLibroIT` con `@DisplayName("RULE-014 …")`: ISBN duplicado, precio
  −5 y descuento 120 se rechazan en la base de datos, en
  `backend/src/test/java/bookstore/catalogo/ficha/RestriccionesLibroIT.java`
- [x] T004 Comprobar que T003 pasa con la V1 de 001 (D07). Si falta alguna restricción, se pide en
  #20: 002 no añade `V11`
- [x] T005 Migración `V10__ficha_valoraciones_y_autor_comentario.sql`: tabla `valoracion` y columna
  `comentario.autor_id` (data-model.md)
- [x] T006 [P] Ampliar la prueba `CalculadoraPreciosTest` de 001
  (`backend/src/test/java/bookstore/catalogo/precio/`) con `@DisplayName("RULE-001 …")`,
  `("RULE-002 …")` y `("RULE-026 …")`: 30/11.1 → 26.67 y ahorro 3.33; 145/56.5 → 63.08; 70.35/21.6 →
  55.15; descuento nulo → precio de lista; escala 2 en todos los resultados
- [x] T007 Añadir el ahorro a la `CalculadoraPrecios` de 001 (`BigDecimal`, escala 2, `HALF_UP`,
  research R1) en `backend/src/main/java/bookstore/catalogo/precio/CalculadoraPrecios.java`; avisar
  en la PR porque es una pieza de 001

**Punto de control**: base de datos y cálculo listos.

---

## Fase 3: Historia 1 · Consultar la ficha (P1) 🎯 MVP

### Pruebas (antes de implementar)

- [x] T008 [P] [US1] Prueba `FichaLibroApiIT` con `@DisplayName("RULE-013 …")`: los 60 libros devuelven
  un ISBN de 10 caracteres sin espacios; el libro 1 devuelve `1592531938`
- [x] T009 [P] [US1] En `FichaLibroApiIT`: ficha del libro 1 con importes `30.00`, `11.10`, `26.67`,
  `3.33`, autores ordenados por nombre y categoría; libro inexistente → 404 e id no numérico → 400,
  ambos `problem+json` sin trazas (`@DisplayName("RULE-001 …")` para los importes de la API)
- [x] T010 [P] [US1] Prueba unitaria de formato en `frontend/src/lib/formato.test.ts` con
  `test('RULE-026 …')`: `26.67` → «26,67 €», `1234.50` → «1.234,50 €», `11.10` → «11,1 %», `56.50` →
  «56,5 %»

### Implementación

- [x] T011 [P] [US1] DTO `FichaLibroDto`, `ImportesDto`, `AutorDto`, `CategoriaResumenDto` en
  `backend/src/main/java/bookstore/catalogo/ficha/dto/`
  - Hecho con `FichaLibroDto`, `ImportesDto`, `ValoracionDto` y `PaginaDto`; autores y categoría usan la
    `Referencia` de 001 (`{id, nombre}`), que es la forma que fija el contrato.
- [x] T012 [US1] Consulta de lectura del libro con autores y categoría, y recuentos de comentarios y
  reseñas, en `backend/src/main/java/bookstore/catalogo/ficha/persistencia/`
- [x] T013 [US1] `FichaLibroService.obtenerFicha(id)` (usa T007 y T012) en
  `backend/src/main/java/bookstore/catalogo/ficha/FichaLibroService.java`
- [x] T014 [US1] `GET /api/catalogo/libros/{id}` en `FichaLibroController`, público y documentado en
  OpenAPI según el contrato
- [x] T015 [P] [US1] `frontend/src/lib/formato.ts` (research R2)
- [x] T016 [US1] Página `frontend/src/app/libros/[id]/page.tsx` con `DatosLibro`, `Importes` y
  `Valoracion` (solo lectura, «Sin valoraciones» o media con un decimal y votos), un hueco reservado
  para la acción de añadir al carrito de 003/004 (FR-011), marcador accesible si no hay portada y
  «Sin categoría» si no la tiene, y `loading.tsx`, `not-found.tsx` y `error.tsx`
- [x] T017 [US1] Prueba Playwright `frontend/e2e/ficha-libro.spec.ts` con `test('RULE-026 …')`
  (ficha del libro 2: «63,08 €» y «56,5 %»), `test('RULE-013 …')` (ISBN de 10 en pantalla), análisis
  axe sin infracciones graves ni críticas, el precio de venta visible sin desplazarse (SC-005) y
  capturas en 375, 768 y 1280 px

**Punto de control**: la ficha se ve completa y sus importes coinciden con el legacy (quickstart §2).

---

## Fase 4: Historia 2 · Comentarios y reseñas (P2)

### Pruebas (antes de implementar)

- [x] T018 [P] [US2] Prueba `PermisosFichaIT` con `@DisplayName("RULE-018 …")`: POST, PUT y DELETE
  sobre `/api/catalogo/libros/1/resenas` y `/resenas/1` nunca devuelven 2xx, como visitante, cliente
  y administrador, y la reseña sigue igual; lo mismo para PUT y DELETE sobre
  `/api/catalogo/libros/1/comentarios/1` (FR-021)
- [x] T019 [P] [US2] Prueba de listados en `FichaLibroApiIT`, con datos de prueba propios porque la
  semilla no cubre estos escenarios (todos los libros tienen una reseña y ninguno más de 5
  comentarios): un libro de prueba con 3 comentarios y sin reseñas da 3 y 0 (escenario 2.1); con 12
  comentarios de prueba, la página 0
  trae 10 del más antiguo al más reciente y la 1 trae 2; reseñas de la más reciente a la más antigua,
  5 por página; recuentos `numComentarios`/`numResenas`, que suman 88 y 60 en los 60 libros migrados
  (RULE-008, RULE-030, RULE-031, SC-003)

### Implementación

- [x] T020 [P] [US2] DTO `ComentarioDto`, `ResenaDto` y `Pagina<T>`
- [x] T021 [US2] Listados paginados en `FichaLibroService` y `GET .../comentarios` y `GET .../resenas`
  en `FichaLibroController`; ninguna operación de escritura sobre reseñas
- [x] T022 [US2] `ListaComentarios` y `ListaResenas` con paginación accesible y estado vacío, en
  `frontend/src/components/ficha/`
- [x] T023 [US2] Ampliar `frontend/e2e/ficha-libro.spec.ts`: el libro 11 muestra 4 comentarios en
  orden y su reseña, sin enlaces de editar ni borrar

### Añadido durante la implementación

- [x] T023b [US1] Migración `V11__ficha_textos_legibles.sql` y prueba `TextosLegiblesIT` (**Cambio
  intencionado**): la semilla guarda los saltos de línea como el texto «\n» y algunos caracteres como
  códigos («\92s»), y el legacy los muestra así. Se convierten en 141 descripciones, comentarios y
  reseñas; no afecta a títulos, autores ni categorías.

**Punto de control**: historias 1 y 2 completas sin depender de 004.

---

## Fase 5: Historia 3 · Comentar y valorar (P3)

**Depende de la pieza mínima de identidad de 004** (inicio de sesión y cuentas de prueba), PR #30. Hecha
por `abcb5-ua` en la rama `002-historia-3`. Las FK de `valoracion` y `comentario` a `usuario` van en V30
de 004 (D19), así que esta historia no añade migraciones. Escrituras con SQL directo
(`FichaEscrituras`), como las lecturas de `FichaConsultas`, en lugar de entidades JPA (T026).

### Pruebas (antes de implementar)

- [x] T024 [P] [US3] En `PermisosFichaIT`, `@DisplayName("RULE-010 …")`: `POST .../comentarios` y
  `PUT .../valoracion` sin sesión → 401 y no se guarda nada; con sesión y sin CSRF → 403
- [x] T025 [P] [US3] Prueba `ComentariosValoracionesIT`: comentario vacío o de más de 10.000
  caracteres → 400; «Muy útil» → 201 con fecha del servidor, autor guardado y recuento +1 (RULE-012);
  valor 0 o 9 → 400 (RULE-011); votos 4 y 1 de dos usuarios → media `2.5` y 2 votos; el mismo usuario
  vota 4 y luego 2 → 1 voto y media `2.0` (RULE-006)

### Implementación

- [x] T026 [P] [US3] Entidades y repositorios `Valoracion` y autor de `Comentario` en
  `backend/src/main/java/bookstore/catalogo/ficha/persistencia/`
- [x] T027 [US3] `FichaLibroService.comentar(...)` y `valorar(...)` con validación en el servidor y
  *upsert* del voto; `POST .../comentarios` y `PUT .../valoracion` autenticados en
  `FichaLibroController`; reglas de seguridad añadidas a la configuración de 001 (aviso en la PR)
- [x] T028 [US3] `FormularioComentario` y `FormularioValoracion` con etiquetas, errores anunciados y,
  sin sesión, enlace para iniciar sesión, en `frontend/src/components/ficha/`
- [x] T029 [US3] Ampliar `frontend/e2e/ficha-libro.spec.ts`: un usuario comenta y valora; un visitante
  ve la invitación a iniciar sesión

---

## Fase 6: Cierre

- [x] T030 Completar en `docs/trazabilidad.md` el nombre real de cada prueba de 002 y el resumen P0
- [x] T031 Ejecutar quickstart §1–§3 y guardar la salida real en `docs/evidencias/002-pruebas.txt`
- [x] T032 Redactar los apartados de 002 en `docs/memoria.md` (diseño, implementación y pruebas)
- [x] T033 (#18; la historia 3, en #31) Abrir la PR de 002 hacia `main` lista para revisión, con el aviso de piezas comunes
  (`CalculadoraPrecios` y configuración de seguridad)

## Dependencias

- Fase 1 → Fase 2 → historias. La historia 1 es el MVP; la 2 solo necesita la 1; la 3 necesita además
  004.
- Dentro de cada historia: pruebas → DTO/persistencia → servicio → controlador → interfaz → e2e.
- Reglas P0 y sus pruebas: RULE-001 (T006, T009), RULE-010 (T024), RULE-013 (T008, T017), RULE-014
  (T003), RULE-018 (T018), RULE-026 (T006, T010, T017).

## Paralelismo

- T003 y T006 en paralelo; T008, T009 y T010 en paralelo; T011 y T015 en paralelo.
- El frontend (T015–T016) puede avanzar contra el contrato con datos simulados mientras se hace T012–T014.
