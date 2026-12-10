# Matriz de trazabilidad

Une las dos fases: regla legacy (`analysis/BookStore/BUSINESS_RULES.md`) → requisito (`specs/NNN-…/spec.md`)
→ prueba automática que la verifica → estado. Una fila por cada regla de los módulos Catálogo y Carrito.

Estados posibles:

- **Conservada**: el sistema nuevo mantiene el comportamiento; la prueba lo demuestra.
- **Cambio intencionado**: el comportamiento cambia a propósito; el FR lo marca y lo justifica.
- **Corregida**: la regla extraída era inexacta; se cita la corrección hecha al revisarla.
- **Descartada**: alucinada, solo en comentarios o fuera de alcance (justificar en la memoria).

Toda regla **P0** de estos módulos necesita al menos una prueba que la nombre (por ejemplo
`@DisplayName("RULE-012 …")` en JUnit o `test('RULE-012 …')` en Playwright) y que se ejecute en CI.

| Regla | Prioridad | Requisito | Prueba que la verifica | Estado |
|---|---|---|---|---|
| RULE-001 | P0 | 002 · FR-002, FR-003, FR-005 | _pendiente (tasks de 002)_ | Conservada la fórmula; Cambio intencionado: redondeo HALF_UP a 2 decimales y descuento vacío = 0 % |
| RULE-002 | P1 | 002 · FR-004 | _pendiente_ | Cambio intencionado: el ahorro se muestra al cliente |
| RULE-003 | P1 | 002 · FR-022 | — | Descartada: «Compute Saving» es de Administración (fuera de alcance) |
| RULE-006 | P1 | 002 · FR-020 | _pendiente_ | Cambio intencionado: media de todos los votos, un voto por usuario |
| RULE-008 | P2 | 002 · FR-012 | _pendiente_ | Conservada |
| RULE-010 | P0 | 002 · FR-016 (comentar y valorar); 003/004 (comprar) | _pendiente_ | Cambio intencionado: la sesión se exige en el servidor |
| RULE-011 | P1 | 002 · FR-019 | _pendiente_ | Cambio intencionado: el servidor rechaza valores fuera de 1–5 |
| RULE-012 | P1 | 002 · FR-017, FR-018, FR-021 | _pendiente_ | Conservada; Cambio intencionado: se guarda el autor |
| RULE-013 | P0 | 002 · FR-007, FR-008 (normaliza la migración de 001) | _pendiente_ | Conservada (ISBN de 10); datos normalizados con `trim` |
| RULE-014 | P0 | 002 · FR-008 | _pendiente_ | Cambio intencionado: restricciones en el esquema |
| RULE-018 | P0 | 002 · FR-015 | _pendiente_ | Cambio intencionado: nadie edita ni borra reseñas desde el catálogo; se rechaza en el servidor |
| RULE-023 | P1 | 002 · FR-014 (solo lectura) | _pendiente_ | Conservada la lectura; alta y edición fuera de alcance |
| RULE-026 | P0 | 002 · FR-005, FR-006 | _pendiente_ | Cambio intencionado: formato español y descuento como porcentaje |
| RULE-030 | P2 | 002 · FR-009, FR-013, FR-014 (ficha) | _pendiente_ | Conservada (comentarios 10, reseñas 5); Cambio intencionado: autores sin paginar |
| RULE-031 | P2 | 002 · FR-009, FR-013, FR-014 (ficha) | _pendiente_ | Conservada |
| _resto de reglas: las añade cada especificación_ | | | | |

## Resumen de cobertura P0

| Especificación | Reglas P0 | Con prueba | Cambio intencionado | Descartadas |
|---|---|---|---|---|
| 001 | — | — | — | — |
| 002 | 6 (001, 010, 013, 014, 018, 026) | 0 (pendiente de tasks) | 5 | 0 |
| 003 | — | — | — | — |
| 004 | — | — | — | — |
