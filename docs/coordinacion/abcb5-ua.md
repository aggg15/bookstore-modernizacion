# Coordinación · siguientes pasos de `abcb5-ua`

Documento de traspaso de `aggg15` para `abcb5-ua` y para el agente de IA con el que trabaje. Su
objetivo es que los dos sigamos el mismo proceso. Si eres un agente de IA, lee primero `CLAUDE.md`
(manda sobre este documento), luego `.specify/memory/constitution.md` y después este fichero.

- **Estado a fecha de:** 2026-12-10 (tarde). La constitución 1.0.0 está ratificada e integrada (#15),
  junto con #16 (Node 24) y #17 (reparto). 001 tiene spec, plan, tareas e informe de analyze en la
  rama `001-catalogo-navegacion` (PR #20, borrador).
- **Actualización:** este fichero no es una fuente de verdad. Cuando cambie el estado, se actualiza
  en una PR o se borra. Si contradice `CLAUDE.md`, la constitución o lo que diga GitHub (issues y
  PR), se sigue a estos y se avisa a `aggg15`.

## Dónde estamos

- **F0 · Preparación (#8).** Hecha, salvo los nombres académicos, el número de grupo y las fechas.
- **F1 · Análisis (#1).** Cerrada (`v0-analisis`).
- **F2 · Constitución (#9).** Ratificada e integrada.
- **001** (`aggg15`, #2, PR #20):
  - spec aclarada (`001-clarify`), plan, contrato, `tasks.md` (T001–T049, cada tarea con su
    responsable) e informe de analyze;
  - tu frontend base (#19) y tus pantallas (#21), revisados, aprobados e integrados en la rama de
    001.
- **002** (tuya, #18): spec y plan aprobados por `aggg15`. Puedes implementar en cuanto exista el
  esqueleto del backend de 001 (T001–T019).

## Tus tareas ahora (001)

Los identificadores son los de `specs/001-catalogo-navegacion/tasks.md`. Marca `[x]` en ese fichero
cada tarea que cierres.

- **Hechas:** A (base de #19), B (pantallas, T027, T028, T031, T034 y T038), E (ajustes de 002) y F
  (revisión del plan).
- **T039 · `compose.yaml`, `.env.example` y proxy nginx.** Empieza cuando `aggg15` suba
  `backend/Dockerfile` (T003); te avisará en #2.
- **T040 · Playwright contra la pila real**, con evidencias en `docs/evidencias/`. Incluye:
  - un recorrido con la API fallando (`MensajeError` y «Reintentar», FR-017);
  - conservar siempre las capturas de los tres anchos como artefacto.
- **T041 · Retirar la simulación de la imagen.** El informe de analyze la marca **CRITICAL (C1)**: la
  simulación repite reglas de negocio en la interfaz, y la constitución (II) lo prohíbe. Es
  **condición para integrar #20**. Si prefieres cerrarla antes (por ejemplo, con una compilación de
  pruebas que la excluya), dilo en #20.
- **T042 · Ruta de salud del frontend** que no dependa de la API (revisión de #19).
- **T043 · Texto de «Categoría no encontrada» en el HTML inicial** (revisión de #21).
- **T049 · Revisión final de #20.** La apruebas e integras tú, el mismo día (D09), y pones la
  etiqueta `001-implementada`.

## Después

- **004** empieza cuando exista la etiqueta `003-clarify` (`aggg15` te avisa).
  - Reglas P0: RULE-019 y RULE-022.
  - Decisiones: P02, P03 y P05.
  - Cambios intencionados según `docs/memoria.md` §2.3:
    - el carrito sobrevive a la sesión;
    - un visitante puede comprar con su identificador.
  - Seguridad: no migrar cuentas del legacy, hash adaptativo y el carrito solo lo ve su dueño.
  - Migraciones V30–V39.
- **F6:** la lideras tú (#10).
- **F7:** apartados comunes de la memoria (#11).
- **Revisión de 001 y 003:** lees el diff, pruebas al menos un escenario y apruebas por escrito.
  Integra quien tenga la aprobación, el mismo día (D09).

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
