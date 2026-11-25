## Especificación y alcance

Especificación (`specs/NNN-…`) y fase (análisis, specify/clarify, plan/tasks/analyze, implement):

Requisitos (FR-xxx) y reglas legacy (RULE-xxx) afectados:

Cambios intencionados de comportamiento respecto al legacy (si los hay, con su justificación):

## Coordinación

Cambios en piezas comunes que debe conocer el compañero (migraciones Flyway, contrato OpenAPI,
entidades compartidas, compose.yaml, constitución):

## Validación

Comandos ejecutados y resultado (distinguir local de CI). Pruebas que nombran reglas P0:

## Revisión del compañero

- [ ] Respeta la constitución y el alcance de la especificación; `legacy/` no se ha tocado.
- [ ] Cada FR cita su RULE-xxx y `docs/trazabilidad.md` está actualizado.
- [ ] Las pruebas pasan y las reglas P0 del alcance tienen una prueba que las nombra.
- [ ] El revisor ha comprobado al menos un escenario Dado/Cuando/Entonces y ha dejado comentarios por escrito en GitHub.

No marcar revisiones pendientes como hechas. Una PR corresponde a una sola especificación.
