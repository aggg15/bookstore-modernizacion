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
| RULE-016 | P0 | 001 FR-014 | `JerarquiaCategoriasIT` · «RULE-016 no se puede crear un tercer nivel», «… padre de sí misma», «… ciclo 1 → 9 → 1 del legacy», «… raíz con hijas no puede pasar a tener padre» | **Cambio intencionado**: dos niveles y sin ciclos, garantizado por la base de datos (disparador `categoria_dos_niveles`) |
| RULE-017 | P0 | 001 FR-015 | `CatalogoSoloLecturaIT` · «RULE-017 el catálogo es de solo lectura para cualquiera» (POST, PUT, PATCH y DELETE sobre las 5 rutas, con y sin CSRF → 403/405; recuentos sin cambios) | **Cambio intencionado**: sin administración, nadie modifica el catálogo desde la aplicación |
| RULE-025 | P0 | 001 FR-016 | — | **Descartada (fuera de alcance: Administración)**. La tarjeta se corrigió en la revisión (memoria §2.3) y sus defectos quedan para una futura especificación de Administración |
| RULE-001 | P0 | 001 FR-005 (también 002 y 003) | `CalculadoraPreciosTest` · «RULE-001 precio de venta con 2 decimales HALF_UP (D06)»; `CategoriasApiIT` · «FR-005 cada libro del listado lleva autores, precio y miniatura» (25.22) | Conservada en los listados de 001; el redondeo por línea de D06 lo prueba 003 |
| RULE-013 | P0 | 001 FR-013 (validación de la ficha: 002) | `MigracionCatalogoIT` · «RULE-013 la migración quita los espacios de ISBN, títulos y nombres» (todos los ISBN miden 10) | Conservada en los datos migrados; la validación de alta es de Administración |
| RULE-007 | P1 | 001 FR-004 | `CategoriasApiIT` · «RULE-007 una raíz muestra los libros de sus subcategorías» (raíz 1 → 18) | **Cambio intencionado**: una raíz muestra los libros de sus subcategorías |
| RULE-027 | P1 | 001 FR-007 a FR-009 | `BusquedaApiIT` · «RULE-027 busca en el título…», «… en el ISBN», «… en los autores asociados», «… % y _ son literales» | **Cambio intencionado**: búsqueda pública, un solo texto, autores asociados y comodines literales |
| RULE-028 | P2 | 001 FR-002 | `DestacadosApiIT` · «RULE-028 destacados por título», «RULE-028 sin destacados la lista está vacía»; `MigracionCatalogoIT` · «RULE-028 la marca de destacado se migra» | Conservada |
| RULE-030 | P2 | 001 FR-003, FR-010 | `CategoriasApiIT` · «RULE-030 libros de una categoría en páginas de 20»; `BusquedaApiIT` · «RULE-030 búsqueda vacía: 60 libros en 6 páginas de 10» | Conservada (20 en categorías, 10 en búsqueda) |
| RULE-031 | P2 | 001 FR-001, FR-003, FR-010 | `CategoriasApiIT` · «RULE-031 árbol de categorías por nombre en cada nivel», «RULE-031 libros de «Art» por título»; `BusquedaApiIT` · «RULE-031 resultados por título» | Conservada en categorías; **Cambio intencionado** en la búsqueda (por título, no por ISBN) |
| — (FR-006) | — | 001 FR-006 | `RelacionadasApiIT` · «FR-006 categorías relacionadas, dirigidas y por nombre» | Conservada (comportamiento de `hinu3`, sin regla extraída) |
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
| _003_ | | | | _las filas las añade cada especificación al implementarse_ |

## Resumen de cobertura P0

| Especificación | Reglas P0 | Con prueba | Cambio intencionado | Descartadas |
|---|---|---|---|---|
| 001 | 3 (RULE-016, RULE-017, RULE-025) | 2 (RULE-016, RULE-017) | 2 (RULE-016, RULE-017) | 1 (RULE-025) |
| 002 | 6 (001, 010, 013, 014, 018, 026) | 0 (pendiente de tasks) | 5 | 0 |
| 003 | — | — | — | — |
| 004 | — | — | — | — |
