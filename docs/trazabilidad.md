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
| RULE-015 | P1 | 001 FR-016 | — | **Descartada (fuera de alcance: Administración)**: el alta y la edición de categorías no se modernizan. El nombre sigue siendo obligatorio en la base de datos (`V1`, `not null`) |
| RULE-024 | P1 | 001 FR-016 | — | **Descartada (fuera de alcance: Administración)**: guardar categorías no se moderniza |
| — (FR-006) | — | 001 FR-006 | `RelacionadasApiIT` · «FR-006 categorías relacionadas, dirigidas y por nombre» | Conservada (comportamiento de `hinu3`, sin regla extraída) |
| RULE-001 | P0 | 002 · FR-002, FR-003, FR-005 | `CalculadoraPreciosTest` · «RULE-001 descuento vacío = 0 %…»; `FichaLibroApiIT` · «RULE-001 la ficha del libro 1 trae los importes calculados en el servidor»; e2e `ficha-libro.spec.ts` · «RULE-001 la ficha del libro 1 coincide con el legacy…»; `docs/evidencias/002-comparar-legacy.py` (60 de 60 libros) | Conservada la fórmula; **Cambio intencionado**: redondeo HALF_UP a 2 decimales y descuento vacío = 0 % |
| RULE-002 | P1 | 002 · FR-004 | `CalculadoraPreciosTest` · «RULE-002 el ahorro es precio de lista menos precio de venta, con 2 decimales» | **Cambio intencionado**: el ahorro se muestra al cliente |
| RULE-003 | P1 | 002 · FR-022 | — | Descartada: «Compute Saving» es de Administración (fuera de alcance) |
| RULE-006 | P1 | 002 · FR-020 | `ComentariosValoracionesIT` · «RULE-006 sin valoraciones, un voto de 4 deja la media en 4.0», «RULE-006 votos 4 y 1 de dos usuarios dan una media de 2.5 con 2 votos», «RULE-006 el mismo usuario vota 4 y luego 2: un solo voto y media 2.0»; `FormularioValoracion.test.tsx` · «RULE-006 envía el voto y anuncia la media nueva»; e2e `ficha-libro.spec.ts` · «RULE-012 RULE-006 un cliente comenta y valora el libro»; la lectura «Sin valoraciones» la comprueba `FichaLibroApiIT` | **Cambio intencionado**: media de todos los votos, un voto por usuario (el legacy hacía la semisuma con la nota anterior) |
| RULE-008 | P2 | 002 · FR-012 | `FichaLibroApiIT` · «RULE-008 recuentos de comentarios y reseñas: 88 y 60…», «RULE-008 un libro con 3 comentarios y sin reseñas da 3 y 0» | Conservada |
| RULE-010 | P0 | 002 · FR-016 (comentar y valorar); 003/004 (comprar) | `PermisosFichaIT` · «RULE-010 sin sesión no se puede comentar ni valorar, aunque se llame directamente a la API» (401, nada guardado), «RULE-010 con sesión pero sin token CSRF no se comenta ni se valora (403)»; `ParticipacionLibro.test.tsx` · «RULE-010 un visitante ve la invitación a iniciar sesión, que vuelve a la ficha»; e2e `ficha-libro.spec.ts` · «RULE-010 un visitante ve la invitación a iniciar sesión para comentar o valorar» | **Cambio intencionado**: la sesión (de 004) se exige en el servidor en cada petición; el legacy solo ocultaba los botones |
| RULE-011 | P1 | 002 · FR-019 | `ComentariosValoracionesIT` · «RULE-011 una valoración de 0 o de 9 se rechaza» (también 4.5 y nulo); `FormularioValoracion.test.tsx` · «RULE-011 solo ofrece valores enteros de 1 a 5» | **Cambio intencionado**: el servidor rechaza valores fuera de 1–5 |
| RULE-012 | P1 | 002 · FR-017, FR-018, FR-021 | `ComentariosValoracionesIT` · «RULE-012 «Muy útil» se publica con la fecha del servidor, el autor guardado y el recuento +1», «RULE-012 un comentario vacío o de más de 10.000 caracteres se rechaza y no se guarda»; `FormularioComentario.test.tsx` · «RULE-012 …»; e2e `ficha-libro.spec.ts` · «RULE-012 RULE-006 un cliente comenta y valora el libro»; longitud 1–10.000 también en la base de datos (V10) | Conservada; **Cambio intencionado**: se guarda el autor (no se publica) |
| RULE-013 | P0 | 002 · FR-007, FR-008 | `FichaLibroApiIT` · «RULE-013 los 60 libros devuelven un ISBN de 10 caracteres sin espacios»; e2e `ficha-libro.spec.ts` · «RULE-013 el ISBN se muestra con 10 caracteres y sin espacios» | Conservada (ISBN de 10); datos normalizados con `trim` |
| RULE-014 | P0 | 002 · FR-008 | `RestriccionesLibroIT` · «RULE-014 un ISBN repetido se rechaza», «… precio de lista negativo…», «… descuento fuera de 0–100…», «… sin título…», «… sin ISBN…» | **Cambio intencionado**: restricciones en el esquema (V1 de 001, D07) |
| RULE-018 | P0 | 002 · FR-015, FR-021 | `PermisosFichaIT` · «RULE-018 nadie crea, edita ni borra reseñas, ni edita o borra comentarios, desde la API» (visitante, cliente y administrador, con y sin CSRF); e2e `ficha-libro.spec.ts` · «RULE-018 el libro 11 muestra sus comentarios en orden y su reseña, sin editar ni borrar» | **Cambio intencionado**: nadie edita ni borra reseñas desde el catálogo; se rechaza en el servidor |
| RULE-023 | P1 | 002 · FR-014 (solo lectura) | `FichaLibroApiIT` · «RULE-030 RULE-031 reseñas de la más reciente a la más antigua, 5 por página» | Conservada la lectura; alta y edición fuera de alcance |
| RULE-026 | P0 | 002 · FR-005, FR-006 | `CalculadoraPreciosTest` · «RULE-026 los importes salen como cadenas con exactamente 2 decimales»; `formato.test.ts` · «RULE-026 importe con dos decimales…», «RULE-026 separador de miles…», «RULE-026 el descuento se muestra como porcentaje…»; e2e `ficha-libro.spec.ts` · «RULE-026 importes del libro 2 en formato español: 63,08 € y 56,5 %» | **Cambio intencionado**: formato español y descuento como porcentaje |
| RULE-030 | P2 | 002 · FR-009, FR-013, FR-014 | `FichaLibroApiIT` · «RULE-030 RULE-031 comentarios del más antiguo al más reciente, 10 por página», «… reseñas …, 5 por página» | Conservada (comentarios 10, reseñas 5); Cambio intencionado: autores sin paginar |
| RULE-031 | P2 | 002 · FR-009, FR-013, FR-014 | `FichaLibroApiIT` · «RULE-030 RULE-031 comentarios…», «RULE-030 RULE-031 reseñas…» | Conservada |
| RULE-004 | P0 | 003 FR-006 | `CalculadoraImportesCarritoTest` · «RULE-004 importe de línea = importe unitario × cantidad» (26.67 × 2 = 53.34; 55.15 × 2 = 110.30); `AnadirAlCarritoIT` · «RULE-004 RULE-005 importes de los escenarios de la US1»; `ImportesPropiedadesTest` · «SC-001 en 100 carritos al azar el total es la suma exacta de las líneas» | **Cambio intencionado (D06)**: decimales exactos sobre el precio ya redondeado; 2 × 55.1544 se mostraba 110,31 € y ahora 110,30 € |
| RULE-005 | P0 | 003 FR-007 | `CalculadoraImportesCarritoTest` · «RULE-005 total = suma de las líneas; vacío = 0.00»; `AnadirAlCarritoIT` · «RULE-004 RULE-005 importes de los escenarios de la US1» (116.42); `CantidadesIT` · «RULE-021 «−» en 1 quita la línea» (total 0.00) | **Cambio intencionado**: el total coincide siempre con la suma de lo mostrado (el legacy sumaba 126,15 € con dos líneas de 63,08 €) y vale 0,00 € sin líneas |
| RULE-009 | P0 | 003 FR-003, FR-011 | `AnadirAlCarritoIT` · «RULE-009 la cantidad debe ser un entero entre 1 y 99» (0, −3, 100, nulo, vacío, «abc» y 1.5 → 400), «RULE-009 sin cantidad se rechaza»; `CantidadesIT` · «FR-011 RULE-009 escribir una cantidad no válida se rechaza»; `MigracionCarritoIT` · «FR-003 cantidad 0 rechazada», «FR-003 cantidad 100 rechazada» | **Cambio intencionado**: de 1 a 99 (el legacy aceptaba 0 y −3) |
| RULE-010 | P0 | 003 FR-013 | `AnadirAlCarritoIT` · «RULE-010 un visitante sin cuenta puede añadir» | **Cambio intencionado**: el carrito no requiere cuenta (el legacy solo mostraba «Buy» con sesión, sin comprobarlo en el servidor) |
| RULE-019 | P0 | 003 FR-002 | `AnadirAlCarritoIT` · «RULE-019 el carrito se crea con el primer libro y se reutiliza»; `CarritoConcurrenciaIT` · «RULE-019 diez altas simultáneas con la misma cookie crean un solo carrito»; `MigracionCarritoIT` · «RULE-019 un solo carrito por propietario»; e2e `ficha-libro.spec.ts` · «RULE-019 añadir desde la ficha» (T042) | Conservada la creación al añadir el primer libro; **Cambio intencionado**: un solo carrito aunque haya doble clic |
| RULE-020 | P0 | 003 FR-004, FR-005 | `AnadirAlCarritoIT` · «RULE-020 el importe unitario queda congelado», «FR-005 añadir un libro que ya está suma la cantidad a su línea»; `MigracionCarritoIT` · «FR-005 una sola línea por libro» | Conservado el precio congelado; **Cambio intencionado**: repetir un libro suma a su línea en vez de crear otra |
| RULE-021 | P0 | 003 FR-010 | `CantidadesIT` · «RULE-021 «+» suma 1 y «−» resta 1 a la cantidad guardada», «RULE-021 «−» en 1 quita la línea», «RULE-021 «+» en 99 se rechaza»; `CarritoConcurrenciaIT` · «RULE-021 dos «+» simultáneos suman 2 a la cantidad guardada» | **Cambio intencionado**: se parte de la cantidad guardada, no de la mostrada, y «+» no pasa de 99 |
| RULE-022 | P0 | 003 FR-013, FR-014 | `AislamientoCarritoIT` · «RULE-022 un visitante no ve ni cambia el carrito de otro», «RULE-022 el carrito se recupera tras vaciar la caché de datos», «FR-014 sin token CSRF no se modifica nada», «FR-013 cookie HttpOnly y respuestas sin caché»; reinicio real del backend en `docs/evidencias/003-quickstart.txt` | **Cambio intencionado**: el carrito se guarda en PostgreSQL y sobrevive a un reinicio; sigue ligado a la sesión del navegador (lo duradero es de 004) |
| RULE-026 | P0 | 003 FR-008 | `CalculadoraImportesCarritoTest` · «RULE-026 importes con escala 2»; `AnadirAlCarritoIT` · «RULE-026 un precio enviado por el cliente se ignora (constitución IV)»; `MigracionCarritoIT` · «RULE-026 importe unitario negativo rechazado»; formato en la interfaz: e2e `carrito.spec.ts` · «RULE-004 RULE-005 el carrito muestra líneas y total» (26,67 €, 53,34 € y 116,42 €, T018) | Conservada: euros con dos decimales calculados en el servidor (D06) |
| RULE-001 | P0 | 003 FR-004 | `ConsultasCatalogoIT` · «RULE-001 el catálogo da al carrito el precio de venta redondeado» (26.67, 63.08 y 55.15) | Conservada: el importe unitario es el precio de venta de D06 |
| RULE-029 | P2 | 003 FR-017 | `AnadirAlCarritoIT` · «RULE-029 unidades = suma de las cantidades»; indicador en la cabecera: e2e `carrito.spec.ts` · «RULE-029 «Mi carrito» solo con líneas y con las unidades» (T032) y `IndicadorCarrito.test.tsx` · «RULE-029 sin unidades no se muestra» | Conservado que «Mi carrito» solo aparece con líneas; **Cambio intencionado**: muestra el número de unidades |
| RULE-031 | P2 | 003 FR-009 | `AnadirAlCarritoIT` · «RULE-031 FR-009 las líneas salen en orden de alta» | Conservada en el carrito (orden de alta) |
| RULE-019 | P0 | 004 FR-006, FR-007, FR-008 | `CombinacionCarritosIT` · «RULE-019 al iniciar sesión el carrito de visitante se combina con el de la cuenta (116,42 €)», «RULE-019 RULE-020 el mismo libro en los dos suma las cantidades con el importe de la cuenta (133,35 €)», «RULE-019 sin carrito de visitante…», «RULE-019 sin carrito de cuenta…», «RULE-019 después de combinar, el carrito de visitante ya no existe», «RULE-019 un intento fallido no combina nada», «FR-007 por encima de 99 unidades…», «FR-007 por encima de 50 libros…»; `ConcurrenciaSesionIT` · «RULE-019 dos inicios de sesión a la vez combinan una sola vez»; `MigracionIdentidadIT` · «RULE-019 un carrito es de un visitante o de una cuenta: no de los dos», «… no de ninguno», «RULE-019 una cuenta tiene un solo carrito»; e2e `carrito-persistente.spec.ts` · «RULE-019 iniciar sesión combina el carrito y vuelve a la página» | **Cambio intencionado (D14)**: un carrito por cuenta que se combina al iniciar sesión; en el legacy el carrito era de la sesión HTTP y no había carrito de cuenta |
| RULE-022 | P0 | 004 FR-001, FR-002, FR-003, FR-009, FR-010 | `PersistenciaVisitanteIT` · «RULE-022 la cookie CARRITO dura 30 días y se renueva al cambiar el carrito», «RULE-022 RULE-010 tras cerrar el navegador, la misma cookie recupera el carrito sin cuenta», «FR-003 un carrito de visitante sin cambios en 30 días caduca y se borra», «FR-003 ver el carrito no renueva la caducidad; cambiarlo sí»; `SesionCarritoIT` · «RULE-022 FR-008 un cliente ve y cambia el mismo carrito desde dos navegadores», «RULE-022 FR-010 un cliente no ve ni cambia el carrito de otra cuenta», «RULE-022 FR-010 con sesión no se usa ningún carrito de visitante…», «RULE-022 al cerrar sesión el navegador queda como un visitante nuevo…», «RULE-022 tras cerrar sesión, una operación sobre una línea de la cuenta da 404…», «FR-009 30 minutos sin actividad cierran la sesión», «RULE-022 iniciar sesión con otra cuenta no le pasa el carrito de la primera», «RULE-022 si la cuenta ya no existe, la sesión pasa a visitante»; `AutenticacionIT` (FR-005, FR-011, FR-012, SC-007); e2e `carrito-persistente.spec.ts` · «RULE-022 el carrito del visitante sigue ahí tras cerrar el navegador», «RULE-022 cerrar sesión no deja el carrito a la vista» | **Cambio intencionado (D13, D14, D16)**: el carrito de visitante dura 30 días en el mismo navegador y el de cuenta no caduca; cerrar sesión invalida la sesión de verdad (en el legacy «Logout» no la invalidaba y el carrito seguía a la vista) |
| RULE-010 | P0 | 004 FR-004 | `PersistenciaVisitanteIT` · «RULE-022 RULE-010 tras cerrar el navegador, la misma cookie recupera el carrito sin cuenta»; las de 003 (`AnadirAlCarritoIT` · «RULE-010 un visitante sin cuenta puede añadir») siguen en verde | **Cambio intencionado** (como en 003): el carrito sigue sin requerir cuenta |
| RULE-020 | P0 | 004 FR-006 | `CombinacionCarritosIT` · «RULE-019 RULE-020 el mismo libro en los dos suma las cantidades con el importe de la cuenta (133,35 €)» | Conservado el importe congelado: al combinar no se recalcula ningún precio |
| RULE-029 | P2 | 004 FR-001 | `PersistenciaVisitanteIT` · «RULE-029 FR-003 la tarea de caducidad borra los carritos de visitante caducados y no los de cuenta»; e2e `carrito-persistente.spec.ts` · «RULE-022 el carrito del visitante sigue ahí…» («Mi carrito, 2 artículos» tras reabrir) | Conservado: «Mi carrito» solo aparece con líneas, también tras reabrir el navegador |

## Resumen de cobertura P0

| Especificación | Reglas P0 | Con prueba | Cambio intencionado | Descartadas |
|---|---|---|---|---|
| 001 | 3 (RULE-016, RULE-017, RULE-025) | 2 (RULE-016, RULE-017) | 2 (RULE-016, RULE-017) | 1 (RULE-025) |
| 002 | 6 (001, 010, 013, 014, 018, 026) | 6 | 5 (todas salvo RULE-013; RULE-001 en parte) | 0 |
| 003 | 9 (RULE-004, 005, 009, 010, 019, 020, 021, 022, 026) | 9 | 8 (todas salvo RULE-026; RULE-019 y RULE-020 en parte) | 0 |
| 004 | 2 (RULE-019, RULE-022; RULE-010 de 003 sigue cubierta) | 2 | 2 | 0 |

De las 16 reglas P0, 15 tienen prueba y 1 (RULE-025) está descartada por alcance. Una regla puede contar en
más de una especificación.

## De la regla al commit

Cada regla modernizada, con las tareas y los commits de sus pruebas y de su implementación. Las tareas son las
de `specs/NNN-…/tasks.md`; si son de otra especificación, se indica. Las reglas descartadas (RULE-003,
RULE-015, RULE-024 y RULE-025) no llevan código.

| Regla | Spec | Pruebas: tarea y commit | Implementación: tarea y commit |
|---|---|---|---|
| RULE-016 | 001 | T011 `b0f3ed9` | T012 `b5bf2fb` |
| RULE-017 | 001 | T023 `f684f6d` | T017 `dc43665`; T026 `7be432f` |
| RULE-001 | 001 | T010 `b0f3ed9` | T019 `cd08dec` |
| RULE-013 | 001 | T008 `b0f3ed9` | T014 `b5bf2fb` |
| RULE-007 | 001 | T020 `f684f6d` | T025, T026 `7be432f` |
| RULE-027 | 001 | T035 `f684f6d` | T036, T037 `7be432f` |
| RULE-028 | 001 | T029 `f684f6d` | T014 `b5bf2fb`; T030 `7be432f` |
| RULE-030 | 001 | T021, T035 `f684f6d` | T025, T036 `7be432f` |
| RULE-031 | 001 | T020, T035 `f684f6d` | T025, T036 `7be432f` |
| RULE-001 | 002 | T006 `55b4791`; T009 `e5d7cb2` | T013, T014 `22ca280` |
| RULE-002 | 002 | T006 `55b4791` | T007 `53cc4e7` |
| RULE-006 | 002 | T025 `bc624fd` | T026, T027 `b55fbeb`; T028 `0f0ae7d` |
| RULE-008 | 002 | T019 `e5d7cb2` | T012 `22ca280` |
| RULE-010 | 002 | T024 `bc624fd` | T027 `b55fbeb`; T028 `0f0ae7d` |
| RULE-011 | 002 | T025 `bc624fd` | T027 `b55fbeb`; T028 `0f0ae7d` |
| RULE-012 | 002 | T025 `bc624fd` | T026, T027 `b55fbeb`; T028 `0f0ae7d` |
| RULE-013 | 002 | T008 `e5d7cb2` | T012, T014 `22ca280` |
| RULE-014 | 002 | T003 `55b4791`; 001 T009 `b0f3ed9` | 001 T012 `b5bf2fb` |
| RULE-018 | 002 | T018 `e5d7cb2` | T021 `22ca280` |
| RULE-023 | 002 | T019 `e5d7cb2` | T021 `22ca280` |
| RULE-026 | 002 | T006 `55b4791` | T011 `22ca280`; T016 `96df9f8` |
| RULE-030 | 002 | T019 `e5d7cb2` | T021 `22ca280`; T022 `96df9f8` |
| RULE-031 | 002 | T019 `e5d7cb2` | T021 `22ca280`; T022 `96df9f8` |
| RULE-001 | 003 | T005 `b70cbae` | T008 `f59d16c` |
| RULE-004 | 003 | T003 `b70cbae`; T014 `4d08468` | T009 `906d224` |
| RULE-005 | 003 | T003 `b70cbae`; T014 `4d08468` | T009 `906d224`; T035 `658b6ba` |
| RULE-009 | 003 | T014 `4d08468`; T026 `8b1c07a` | T020 `5e3e97b`; T028 `29f0ccf` |
| RULE-010 | 003 | T014 `4d08468` | T022 `2e87588` |
| RULE-019 | 003 | T014, T015 `4d08468` | T010 `e4888ee`; T020 `5e3e97b` |
| RULE-020 | 003 | T014 `4d08468` | T007 `f10d128`; T020 `5e3e97b` |
| RULE-021 | 003 | T026 `8b1c07a` | T028 `29f0ccf`; T029 `075d5e3` |
| RULE-022 | 003 | T016 `4d08468` | T010 `e4888ee`; T011 `c56b8b4`; T021 `904be50` |
| RULE-026 | 003 | T003 `b70cbae` | T009 `906d224`; T019 `970a172` |
| RULE-029 | 003 | T032 `d041da5` | T034 `5c82112` |
| RULE-031 | 003 | T014 `4d08468` | T010 `e4888ee` |
| RULE-010 | 004 | T007 `9b4847c` | T009 `10d96af` |
| RULE-019 | 004 | T003 `a26207c`; T013, T014 `98bedd2` | T004 `fe829f5`; T019, T020 `ad6f607` |
| RULE-020 | 004 | T013 `98bedd2` | T019 `ad6f607` |
| RULE-022 | 004 | T007 `9b4847c`; T015 `98bedd2`; T024 `3ffd825` | T009–T011 `10d96af`; T018 `3f3c37f`; T026 `8b77ecb` |
| RULE-029 | 004 | T007 `9b4847c`; T008 `9cfb956` | T011 `10d96af` |

La matriz y esta tabla se comprueban con `python3 tools/comprobar-trazabilidad.py`, también en la CI: reglas sin
fila, pruebas citadas que no existen, tareas sin hacer, commits que no citan su tarea y P0 sin una prueba
anterior a la implementación que la completa.

En las P0, la prueba va antes que la implementación, con dos matices que se ven en el historial:

- En 003, el esquema (T007), las entidades (T010) y la cookie (T011) son la base común y van antes que las
  pruebas de la API (T014–T016). Las operaciones que cumplen esas reglas (T020 y T021) van después.
- RULE-014 se prueba y se implementa en 001 (T009 y T012). T003 de 002 la comprueba otra vez sobre el esquema ya
  hecho. Igual pasa con RULE-004: T014 repite por la API lo que T003 ya probaba antes de T009.
