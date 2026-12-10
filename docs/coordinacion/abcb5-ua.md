# Coordinación · siguientes pasos de `abcb5-ua`

Documento de traspaso de `aggg15` para `abcb5-ua` y para el agente de IA con el que trabaje. Su
objetivo es que los dos sigamos el mismo proceso. Si eres un agente de IA, lee primero `CLAUDE.md`
(manda sobre este documento), luego `.specify/memory/constitution.md` y después este fichero.

- **Estado a fecha de:** 2026-12-09, con `main` en `v0-analisis` y la constitución en la PR de
  `000-constitucion`.
- **Actualización:** este fichero no es una fuente de verdad. Cuando cambie el estado, se actualiza
  en una PR o se borra. Si contradice `CLAUDE.md`, la constitución o lo que diga GitHub (issues y
  PR), se sigue a estos y se avisa a `aggg15`.

## Dónde estamos

- **F0 · Preparación (#8).** Hecha, salvo los datos que solo podemos aportar nosotros: nombres
  académicos, número de grupo y fechas del calendario.
- **F1 · Análisis (#1).** Cerrada.
  - La PR #7 está integrada y etiquetada `v0-analisis`.
  - Las reglas P0 de las cuatro especificaciones están revisadas en `docs/memoria.md` §2.3.
- **F2 · Constitución (#9).** `aggg15` ha redactado `.specify/memory/constitution.md` (1.0.0) en la
  rama `000-constitucion`. **Tu aprobación de esa PR es la ratificación.**
- **F3–F5 · Especificaciones.** Sin empezar. Tus especificaciones son **002** (ficha de libro, #3) y
  **004** (carrito persistente, #5). Revisas las de `aggg15`: 001 (#2) y 003 (#4).

## Tarea 0 · Revisar la propuesta de reparto (PR #17)

`aggg15` propone repartir mejor el trabajo, porque hasta ahora casi todo el código y el trabajo común
lo ha hecho `aggg15`. La propuesta está en `docs/agrupamiento.md`, sección «Propuesta de
reequilibrio del trabajo», y te da tareas de desarrollo:

- en 001: el frontend base, `compose.yaml` y `.env.example`, y Playwright con el primer recorrido de
  Catálogo, en la rama `001-base-frontend`, con una PR hacia `001-catalogo-navegacion`;
- liderar F6;
- los apartados comunes de la memoria que faltan.

La propuesta solo vale si apruebas la PR #17. Si quieres cambiar algo, pídelo en la revisión.

Tu agente **no** debe empezar esas tareas hasta que la #17 esté integrada, y entonces las hace
desde tu cuenta. El agente de `aggg15` no hará trabajo asignado a ti.

## Tarea 1 · Revisar y ratificar la constitución (ahora)

1. Lee la PR de `000-constitucion` y comprueba la puerta F2, que está en la issue #9 y en
   `docs/plan-de-trabajo.pdf`:
   - pila y versiones fijadas, y monolito modular con límites explícitos;
   - toda regla P0 tiene al menos una prueba que la nombra y se ejecuta;
   - `BigDecimal`/`numeric`, cálculo y validación en el servidor, y precio histórico en las líneas;
   - seguridad: autorización en el backend, hash adaptativo, CSRF, cookies seguras y respuesta a los
     hallazgos de `ASSESSMENT.md`;
   - calidad: JUnit, Testcontainers con PostgreSQL, al menos un Playwright por módulo, Flyway
     versionado, accesibilidad y diseño adaptable.
2. Fíjate sobre todo en las decisiones que tomó `aggg15` y que tú ratificas:
   - Spring Boot **4.2**, porque la 4.0 deja de tener soporte el 2026-12-31.
   - Node.js **24 LTS**.
   - Rangos de Flyway **001: V1–V9 · 002: V10–V19 · 003: V20–V29 · 004: V30–V39**.
   - Accesibilidad concretada como WCAG 2.2 AA, comprobada con axe en Playwright, y anchos de 375,
     768 y 1280 px.
3. Deja tus comentarios por escrito en la PR.
4. **Fecha de ratificación.** La PR tiene `TODO(RATIFICATION_DATE)`. Como cualquier commit posterior
   anula la aprobación, el orden es este:
   - cuando no te queden cambios que pedir, escribe en la PR que está lista para aprobar;
   - `aggg15` pone la fecha de ese día en un último commit;
   - tú apruebas ese commit, y `aggg15` integra.

## Tarea 2 · Especificar y aclarar 002 (después de integrar la constitución)

002 puede ir en paralelo con 001. Sigue `CONTRIBUTING.md` («Flujo por especificación»):

1. `git switch main && git pull --ff-only` y comprueba la copia del legacy con
   `bash tools/preparar-legacy.sh`.
2. `/speckit-specify`, pidiendo el **número 002** de forma explícita.
   - Entradas: `analysis/BookStore/BUSINESS_RULES.md` (reglas de la ficha), los flujos de
     `analysis/BookStore/topology.json`, `docs/decisiones.md` y `docs/memoria.md` §2.3.
   - Cada FR cita su regla: «FR-00x: … (RULE-0xx)». No se escribe nada de memoria.
   - Tus reglas P0 son **RULE-001, RULE-010, RULE-013, RULE-014, RULE-018 y RULE-026**. Revisa
     también las P1/P2 de la ficha: RULE-002, 003, 006, 008, 011, 012 y 023.
3. `/speckit-clarify`. Decisiones pendientes que ya sabemos:
   - **P04:** moneda, escala y redondeo de precio y ahorro. Hay que coordinarlo con 003 para que el
     carrito redondee igual.
   - **RULE-026:** el descuento se muestra hoy como moneda («€ 11.10») y debería ser un porcentaje.
     Es un «Cambio intencionado».
   - **RULE-002:** ¿se muestra el ahorro en la ficha pública? Hoy no se ve.
   - **RULE-013:** 41 de los 60 ISBN tienen 11 caracteres por un espacio final. La migración V10–V19
     debe normalizarlos.
   - **RULE-010:** «Buy» y «Comment» solo se protegen en la interfaz. Hay que decidir qué puede
     hacer un visitante. Según §2.3, 004 permitirá comprar como visitante (cambio intencionado) y
     «Comment» queda por decidir. Lo que se decida se aplica en el servidor (constitución V).
   - **Visto en la revisión de 001/003:** el formulario de edición de libros no precarga «authors
     list». Solo importa si 002 incluye editar libros (Administración está fuera de alcance).
4. Haz commit, crea la etiqueta `002-clarify` y abre la PR en borrador para que `aggg15` comente la
   spec antes del plan.
5. Pasa a `docs/decisiones.md` las decisiones que cierres (P0x → Dxx) y rellena tus filas de
   `docs/trazabilidad.md`. La tabla sigue vacía desde F1: cada uno añade las reglas de sus
   especificaciones.

## Tarea 3 · 004 (después del clarify de 003)

004 depende de 003. Empieza cuando exista la etiqueta `003-clarify`.

- **Reglas P0:** RULE-019 y RULE-022, ya corregidas en f266f04.
- **Decisiones:** P02 (qué pasa con «Confirm»), P03 (carrito de visitante, expiración y combinación
  al iniciar sesión) y P05 (pieza mínima de identidad).
- **Cambios intencionados** (`docs/memoria.md` §2.3), que se marcan y justifican:
  - el carrito se asocia al usuario y sobrevive a la sesión (RULE-022);
  - un visitante puede comprar, con su identificador de visitante (RULE-010). Hoy solo lo consigue
    llamando directamente a `page4.do`.
- **Seguridad** (constitución V):
  - no migrar ninguna cuenta ni contraseña del legacy;
  - hash adaptativo y política mínima de contraseñas;
  - el carrito solo es accesible para su dueño.
- **Migraciones:** V30–V39.

## Tarea 4 · Revisar 001 y 003 de `aggg15`

Cuando `aggg15` abra la PR en borrador de cada una:
- comenta la spec antes del plan;
- revisa `plan.md`, `contracts/` y `tasks.md`;
- al final, lee el diff, prueba al menos un escenario en la aplicación y aprueba por escrito.

Tú integras y etiquetas `NNN-implementada` en las de `aggg15`, y `aggg15` en las tuyas
(`docs/agrupamiento.md`).

## Pendiente de F0 que es tuyo (#8)

- Comprobar que tienes el plugin `code-modernization` y que `/speckit-specify` aparece en Claude
  Code. Después, marcarlo en la #8.
- Entre los dos: nombres académicos, número de grupo y fechas objetivo (apartado 6 del plan; la
  fecha de entrega está en Moodle).

## Convenciones que tu agente debe respetar

Ya están en `CLAUDE.md` y en la constitución. Se repiten aquí porque son las que más fallan:

- **Legacy:** `legacy/BookStore` es de solo lectura. Para ejecutar el legacy, usa una copia aparte.
  Las pruebas que borran o cambian datos van en una instancia desechable (por ejemplo, en
  `http://localhost:8089` con su propio `docker compose -p …`), nunca en la de 8088.
  `docs/evidencias/revision-p0-001-003/` tiene un cliente HTTP reutilizable para esto.
- **Credenciales:** nunca se reproducen las del legacy, ni en documentos, ni en commits, ni en
  comentarios.
- **Commits:** pequeños y con la especificación y la tarea, por ejemplo
  `feat(002): calcular el precio de venta (T012)`. **Sin** `Co-Authored-By: Claude` ni «Generated
  with Claude Code», ni en commits ni en PR.
- **Spec Kit:** no ejecutar `specify init`. En `tasks.md`, las pruebas de cada regla P0 van antes de
  su implementación, y cada prueba lleva `RULE-xxx` en su nombre visible.
- **Pruebas:** no registrar como ejecutadas pruebas que no se han ejecutado. Las salidas reales van a
  `docs/evidencias/NNN-*.txt`.
- **`main`:** no hacer push directo. Todo entra por PR, con la aprobación del otro y el CI en verde.
- **Revisiones de la IA:** si el agente comprueba algo por ti, dilo en la PR («comprobado con
  Claude Code; veredictos confirmados por `abcb5-ua`»), como hicimos en §2.3.

## Cuándo avisar a `aggg15`

- Antes de tocar piezas comunes: migraciones fuera de tu rango, el contrato OpenAPI común,
  `compose.yaml` o la constitución.
- Si una decisión de 002/004 afecta a 001/003. Por ejemplo, el redondeo (P04) o cómo el carrito
  guarda el precio (RULE-020).
- Si encuentras en el legacy algo que contradice `BUSINESS_RULES.md` o `docs/memoria.md` §2.3.
