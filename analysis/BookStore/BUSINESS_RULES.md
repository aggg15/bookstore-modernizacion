# Reglas de negocio de BookStore: Catálogo y Carrito

Generado con `/code-modernization:modernize-extract-rules BookStore` el 2026-12-03, profundidad **Standard**,
**método B**: en esta sesión no había herramienta Workflow, así que trabajaron tres subagentes
`business-rules-extractor` en paralelo, uno por lente (cálculos; validaciones y elegibilidad; estado y ciclo
de vida). Ejecutado por `aggg15`.

**Alcance** (`CLAUDE.md`): Catálogo y Carrito, más lo que sus especificaciones necesitan de fuera:

- precio y ahorro (opm5 y las vistas derivadas);
- jerarquía y baja de categorías;
- búsqueda (pwu3/pwu15);
- acceso a Administración.

Son 107 ficheros y unas 4.800 líneas de descriptores, Groovy y SQL, más las JSP consultadas para resolver
referencias. Pedidos, Identidad, Administración e Informes no se extraen; lo que toca su frontera está al final.

**Verificación.** Leí cada cita contra el código antes de escribir este fichero. Las reglas de dinero y los
datos de ejemplo se comprobaron contra `WEB-INF/descr/sql/data.sql`. Se corrigieron tres errores de los
subagentes:

- el rango de descuentos de la semilla (1,25–56,5, no 2,5–23,56);
- la categoría 8 tiene 6 libros, no 5;
- la categoría 17 tiene 6 libros: las únicas categorías sin libros son las cuatro raíces.

**Las reglas son una hipótesis:** cada regla P0 se comprueba además contra la aplicación en
`http://localhost:8088` antes de especificar (fase 1, «Revisión humana de las reglas P0»).

Rutas relativas a `legacy/BookStore`. Ninguna credencial aparece en este documento.

## Resumen

| ID | Regla | Categoría | Prioridad | Origen | Confianza |
|---|---|---|---|---|---|
| RULE-001 | Precio de venta = precio de lista menos el descuento porcentual | Calculation | P0 | `WEB-INF/descr/sql/structure.sql:217-219` | High |
| RULE-002 | Ahorro = precio de lista menos precio de venta | Calculation | P1 | `WEB-INF/descr/sql/structure.sql:223-226` | High |
| RULE-003 | «Compute Saving» en la ficha de administración | Calculation | P1 | `WEB-INF/descr/mathu1.descr:4-6` | Medium |
| RULE-004 | Importe de una línea del carrito | Calculation | P0 | `WEB-INF/classes/session_vdb.prepare.sql:29-31` | High |
| RULE-005 | Total del carrito | Calculation | P0 | `WEB-INF/classes/session_vdb.prepare.sql:35-40` | High |
| RULE-006 | Valoración del libro: semisuma con la nota anterior | Calculation | P1 | `WEB-INF/descr/groovy/setratings.groovy:6-11` | Medium |
| RULE-007 | Número de libros de una categoría e indicador «tiene padre» | Calculation | P1 | `WEB-INF/descr/sql/structure.sql:253-257` | High |
| RULE-008 | Número de comentarios y de reseñas de un libro | Calculation | P2 | `WEB-INF/descr/sql/structure.sql:201-205` | High |
| RULE-009 | Cantidad obligatoria al añadir al carrito, sin mínimo ni máximo | Validation | P0 | `WEB-INF/descr/enu2.descr:12-24` | High |
| RULE-010 | «Buy» y «Comment» solo se muestran con sesión iniciada | Validation | P0 | `WEB-INF/descr/page21.descr:167-167` | Medium |
| RULE-011 | Valoración obligatoria entre 1 y 5 | Validation | P1 | `WEB-INF/descr/enu12.descr:12-24` | Medium |
| RULE-012 | Alta de comentario: texto obligatorio, fecha del servidor, sin autor | Validation | P1 | `WEB-INF/descr/enu21.descr:12-24` | High |
| RULE-013 | Ficha de libro: campos obligatorios e ISBN de 10 caracteres | Validation | P0 | `WEB-INF/descr/enu3.descr:66-123` | High |
| RULE-014 | El esquema no exige ningún campo de negocio del libro | Validation | P0 | `WEB-INF/descr/sql/structure.sql:34-50` | High |
| RULE-015 | Nombre de categoría obligatorio | Validation | P1 | `WEB-INF/descr/enu7.descr:28-33` | High |
| RULE-016 | Categoría padre: no puede ser ella misma, pero sí un descendiente | Validation | P0 | `WEB-INF/descr/hinu2.descr:11-15` | High |
| RULE-017 | Administración del catálogo solo para grupos con la vista sv3 | Validation | P0 | `WEB-INF/descr/_model.descr:12-17` | High |
| RULE-018 | Editar o borrar reseñas editoriales: solo el usuario con OID 2 | Validation | P0 | `WEB-INF/descr/page69.descr:73-73` | Medium |
| RULE-019 | El carrito se crea al añadir el primer libro, uno por sesión | Lifecycle | P0 | `WEB-INF/descr/inn11.descr:16-23` | High |
| RULE-020 | Añadir un libro crea siempre una línea nueva con el precio del momento | Lifecycle | P0 | `WEB-INF/descr/oln103.descr:17-17` | High |
| RULE-021 | Botones «+» y «−»: ±1 y la línea se borra al llegar a 0 | Lifecycle | P0 | `WEB-INF/descr/groovy/addORremovefromcart.groovy:9-22` | High |
| RULE-022 | El carrito vive en la sesión HTTP, no en el usuario | Lifecycle | P0 | `WEB-INF/classes/datamodel.xml:82-89` | High |
| RULE-023 | Reseña editorial: la fecha se reescribe al editar y el alta no la asocia al libro | Lifecycle | P1 | `WEB-INF/descr/cru16.descr:11-14` | Medium |
| RULE-024 | Guardar categoría: modificar si llega la clave, crear si no | Lifecycle | P1 | `WEB-INF/descr/inn4.descr:16-22` | Medium |
| RULE-025 | Baja de categoría: directa sin libros; con libros, reasignarlos antes | Lifecycle | P0 | `WEB-INF/descr/switch6.descr:4-23` | High |
| RULE-026 | Formato y redondeo de los importes mostrados | Policy | P0 | `WEB-INF/descr/_i18n.descr:5-15` | Medium |
| RULE-027 | Búsqueda de libros por título, ISBN y autores | Policy | P1 | `WEB-INF/descr/pwu3.descr:9-19` | High |
| RULE-028 | Libros destacados en la portada | Policy | P2 | `WEB-INF/descr/pwu7.descr:9-19` | High |
| RULE-029 | El enlace «My Cart» solo aparece si el carrito tiene líneas | Policy | P2 | `WEB-INF/descr/page21.descr:160-166` | High |
| RULE-030 | Tamaño de página de cada listado | Policy | P2 | `WEB-INF/descr/pwu3.descr:5-5` | Medium |
| RULE-031 | Orden por defecto de los listados | Policy | P2 | `WEB-INF/descr/pwu10.descr:17-30` | Medium |

## Cálculos

### RULE-001: Precio de venta = precio de lista menos el descuento porcentual
**Category:** Calculation
**Priority:** P0
**Source:** `WEB-INF/descr/sql/structure.sql:217-219`
**Plain English:** El precio de venta de un libro es su precio de lista menos el descuento, que es un porcentaje; la base de datos lo calcula en cada consulta (vista `BOOK_PRICE_VIEW`) y nunca lo guarda.
**Specification:**
  Given el libro 1 con precio de lista 30 y descuento 11.1
  When se consulta su precio (ficha `page21`, unidad `dau3`, o al añadirlo al carrito)
  Then el precio de venta es 30 − (30 × 11.1) / 100 = 26.67
  Given el libro 2 con precio de lista 145 y descuento 56.5
  Then el precio de venta es 63.075, sin redondear (el redondeo solo ocurre al mostrarlo, RULE-026)
**Parameters:** divisor 100. `LIST_PRICE` y `DISCOUNT` son `double` (`structure.sql:39,43`). En la semilla, el descuento va de 1,25 a 56,5 y ningún libro lo tiene vacío. La misma fórmula está en `mathu2.descr:4`.
**Edge cases handled:** ninguno explícito. Por la aritmética SQL: descuento NULL da precio NULL; descuento > 100 da precio negativo; descuento negativo da precio mayor que el de lista.
**Suspected defect:** coma flotante binaria (`double`) para dinero; no se valida el rango del descuento; un libro sin descuento queda sin precio en lugar de costar su precio de lista (el descuento no es obligatorio en el formulario, RULE-013).
**Confidence:** High — la fórmula es explícita y coincide en SQL y en `mathu2`. Pregunta para el experto: «¿Rango permitido del descuento (0–100) y escala y redondeo del precio (2 decimales, HALF_UP)?».

### RULE-002: Ahorro = precio de lista menos precio de venta
**Category:** Calculation
**Priority:** P1
**Source:** `WEB-INF/descr/sql/structure.sql:223-226`
**Plain English:** El ahorro de un libro es la diferencia entre su precio de lista y su precio de venta (vista `BOOK_SAVING_VIEW`).
**Specification:**
  Given el libro 1 (lista 30, descuento 11.1, precio de venta 26.67)
  When se consulta su ahorro
  Then el ahorro es 30 − 26.67 = 3.33
**Parameters:** depende de RULE-001.
**Edge cases handled:** `left outer join`: si no hay precio (descuento NULL), el ahorro es NULL.
**Suspected defect:** se calcula, pero ninguna pantalla pública lo muestra: la ficha del libro (`dau3`) no lo incluye y no hay referencias a `savingBean` en los descriptores de Catálogo. Solo aparece en la administración (RULE-003).
**Confidence:** High en la fórmula. Pregunta para el experto: «¿El nuevo catálogo debe mostrar el ahorro al cliente?».

### RULE-003: «Compute Saving» en la ficha de administración
**Category:** Calculation
**Priority:** P1
**Source:** `WEB-INF/descr/mathu1.descr:4-6`
**Plain English:** En la ficha de un libro, el botón «Compute Saving» (módulo `opm5`) calcula el precio con descuento (`mathu2`) y luego el ahorro (`mathu1`, expresión «Listprice - Price»), y escribe el resultado en el campo «saving» del formulario.
**Specification:**
  Given el formulario de libro con precio de lista 30 y descuento 11.1
  When el administrador pulsa «Compute Saving»
  Then `mathu2` calcula 26.67 y `mathu1` debería devolver 30 − 26.67 = 3.33 en «saving»
**Parameters:** divisor 100; resultado `float`; solo en la vista de administración.
**Edge cases handled:** ninguno.
**Suspected defect:** la expresión de `mathu1` usa la variable «Listprice», pero la variable declarada se llama «Listing Price» (`mathu1.descr:4-6`); si se resuelve por nombre exacto, el cálculo falla o da 0. Además, los dos resultados (`ln73`, `oln36`) van al mismo parámetro `ocp9`.
**Confidence:** Medium — hay que probarlo. Pregunta para el experto (o prueba en la aplicación): «Con lista 30 y descuento 11.1, ¿qué muestra “saving” al pulsar Compute Saving: 3.33, 26.67, vacío o un error?».

### RULE-004: Importe de una línea del carrito
**Category:** Calculation
**Priority:** P0
**Source:** `WEB-INF/classes/session_vdb.prepare.sql:29-31`
**Plain English:** El importe de una línea es su cantidad por el importe unitario guardado en la línea; no se vuelve a consultar el precio actual del libro.
**Specification:**
  Given una línea con importe unitario 26.67 y cantidad 2
  When se muestra el carrito
  Then el importe de la línea es 53.34
**Parameters:** `QUANTITY` entero; `UNITARY_AMOUNT` `double` (vista `CART_ITEM_PARTIAL_AMOUNT_VIEW`).
**Edge cases handled:** ninguno: cantidad o importe NULL dan NULL; una cantidad negativa da un importe negativo (posible por RULE-009).
**Suspected defect:** coma flotante y ningún redondeo al calcular.
**Confidence:** High.

### RULE-005: Total del carrito
**Category:** Calculation
**Priority:** P0
**Source:** `WEB-INF/classes/session_vdb.prepare.sql:35-40`
**Plain English:** El total del carrito es la suma de los importes de sus líneas, sin redondear antes; no hay gastos de envío, impuestos ni descuentos de carrito.
**Specification:**
  Given las líneas (libro 1: 26.67 × 2) y (libro 2: 63.075 × 1)
  When se muestra el carrito
  Then el total es 116.415 y se muestra «€ 116.42»
  Given dos líneas del libro 2 (63.075 cada una)
  Then cada línea se muestra como «€ 63.08», pero el total es 126.15: la suma de lo mostrado (126.16) no cuadra con el total mostrado
**Parameters:** ninguno; no existen en el código envío, impuestos ni umbrales.
**Edge cases handled:** carrito sin líneas: `SUM` devuelve NULL y el total sale vacío, no «€ 0.00»; una línea con importe NULL se omite del total sin aviso.
**Suspected defect:** total vacío en un carrito vacío; descuadre entre líneas y total por redondear solo al mostrar.
**Confidence:** High.

### RULE-006: Valoración del libro: semisuma con la nota anterior
**Category:** Calculation
**Priority:** P1
**Source:** `WEB-INF/descr/groovy/setratings.groovy:6-11`
**Plain English:** Si el libro no tenía valoración, la nueva nota pasa a ser su valoración; si ya la tenía, la nueva valoración es la semisuma de la anterior y la nueva nota, no la media de todos los votos.
**Specification:**
  Given un libro con valoración NULL (los 60 libros de la semilla)
  When alguien lo valora con 4
  Then la valoración es 4 («Already Rated?» `inn10` falla → `kln16` pone flag = 1)
  Given el libro con valoración 4
  When alguien lo valora con 1
  Then la valoración es (1 + 4) / 2 = 2.5, que se guarda en `BOOK.RATING` (entero) mediante `mfu8`
**Parameters:** escala 1–5 (RULE-011); peso 50 % para el voto nuevo; no se guarda el número de votos.
**Edge cases handled:** primer voto; cadena vacía cuenta como NULL (`emptyStringAsNull=true`).
**Suspected defect:** el último voto pesa siempre la mitad; «Already Rated?» mira si el libro tiene nota, no si este usuario ya votó, y no hay límite de votos; no se sabe si 2.5 se trunca, se redondea o falla al guardarse en un entero. El administrador puede además sobrescribir la nota desde el formulario del libro (`enu3`).
**Confidence:** Medium. Pregunta para el experto (o prueba en la aplicación): «Con valoración 4 y voto 1, ¿qué guarda el legacy: 2, 3 o error? ¿La regla deseada es la media de todos los votos con un voto por usuario?».

### RULE-007: Número de libros de una categoría e indicador «tiene padre»
**Category:** Calculation
**Priority:** P1
**Source:** `WEB-INF/descr/sql/structure.sql:253-257`
**Plain English:** Cada categoría cuenta los libros asignados directamente a ella (`CATEGORY_BOOKS_VIEW`); ese número decide si se puede borrar sin más (RULE-025).
**Specification:**
  Given la categoría 8 «Architecture», con 6 libros en la semilla
  When se lista en la gestión de categorías
  Then su número de libros es 6
  Given la categoría raíz 1 «Arts & Entertainment», sin libros propios y con 3 subcategorías
  Then su número de libros es 0
**Parameters:** `left join` + `count distinct`. `CATEGORY_HAS_PARENT_VIEW` (`structure.sql:261-264`) da 0 para una raíz y 1 para una subcategoría.
**Edge cases handled:** una categoría sin libros cuenta 0, no NULL.
**Suspected defect:** no cuenta los libros de las subcategorías; `CATEGORY_HAS_PARENT_VIEW` no la usa ningún descriptor.
**Confidence:** High en el cálculo. Pregunta para el experto: «¿El número de libros de una categoría debe incluir sus subcategorías?».

### RULE-008: Número de comentarios y de reseñas de un libro
**Category:** Calculation
**Priority:** P2
**Source:** `WEB-INF/descr/sql/structure.sql:201-205`
**Plain English:** La ficha del libro muestra cuántos comentarios tiene (`BOOK_COMMENTS_VIEW`) y cuántas reseñas editoriales (`BOOK_REWIEWS_VIEW`, `structure.sql:209-213`).
**Specification:**
  Given un libro con 3 comentarios y ninguna reseña
  When se abre su ficha
  Then se muestran 3 comentarios y 0 reseñas
**Parameters:** ninguno.
**Edge cases handled:** sin comentarios o reseñas se muestra 0.
**Confidence:** High.

## Validaciones y elegibilidad

### RULE-009: Cantidad obligatoria al añadir al carrito, sin mínimo ni máximo
**Category:** Validation
**Priority:** P0
**Source:** `WEB-INF/descr/enu2.descr:12-24`
**Plain English:** Para añadir un libro al carrito hay que escribir una cantidad entera; no hay mínimo ni máximo, y el libro lo fija el servidor.
**Specification:**
  Given la página «Add To My Cart» (`page4`) del libro 4
  When se envía la cantidad vacía
  Then falla «Mandatory Field» (`mnd12`), se vuelve a mostrar `page4` y no se crea ninguna línea
  When se envía 0 o −3
  Then pasa la validación y se crea una línea con esa cantidad
**Parameters:** campo `quantity` (`fld2`, entero), obligatorio; `bookid` (`fld3`) es `serverOnly`.
**Edge cases handled:** cantidad vacía rechazada; un valor no numérico lo rechaza presumiblemente la conversión a entero, no una regla explícita.
**Suspected defect:** se aceptan 0 y negativos; `CART_ITEM.QUANTITY` admite NULL en el esquema.
**Confidence:** High (era Medium; comprobado en la aplicación el 2026-12-09: 0 y −3 se aceptan y crean una línea de importe € 0.00 y −€ 35.06; «abc» y «1.5» los rechaza la conversión con «the entered value must be an integer»). Pregunta para el experto: «¿La cantidad mínima es 1, y hay un máximo por línea?».

### RULE-010: «Buy» y «Comment» solo se muestran con sesión iniciada
**Category:** Validation
**Priority:** P0
**Source:** `WEB-INF/descr/page21.descr:167-167`
**Plain English:** En la ficha del libro, los botones «Buy» y «Comment» se ocultan cuando `UserCtxParam == '0'`, es decir, para el visitante sin sesión; la valoración sí se muestra.
**Specification:**
  Given un visitante sin sesión en la ficha del libro
  When se pinta `page21`
  Then no aparecen «Buy» (`ln15`) ni «Comment» (`ln43`) (`page21.jsp:523-530`)
  Given un usuario con sesión iniciada
  Then aparecen los dos
**Parameters:** condición `cexpr17` `UserCtxParam == '0'`, aplicada con `not(...)`.
**Edge cases handled:** ninguno en el servidor: `page4`, `page74` y `page2` tienen `Secure=false` y `CheckPermission=false`.
**Suspected defect:** la restricción solo está en la interfaz: quien llame directamente a `page4` o `page74` puede comprar o comentar sin sesión. La valoración no exige sesión.
**Confidence:** Medium. Pregunta para el experto: «¿Hay que exigir sesión en el servidor para añadir al carrito, comentar y valorar?». Comprobar en la aplicación que un visitante recibe `UserCtxParam = '0'`. Nota para 004: el carrito persistente para visitantes cambiaría esta regla y debe marcarse «Cambio intencionado».

### RULE-011: Valoración obligatoria entre 1 y 5
**Category:** Validation
**Priority:** P1
**Source:** `WEB-INF/descr/enu12.descr:12-24`
**Plain English:** Para valorar un libro se elige un valor entre 1 y 5 en un desplegable, con 1 preseleccionado.
**Specification:**
  Given la ficha de un libro
  When se envía la valoración sin tocarla
  Then se registra 1
  When se elige 5
  Then se envía 5 a «Set Rating» (`opm1`) y se muestra un mensaje de éxito
**Parameters:** opciones `1|2|3|4|5`, valor por defecto 1, obligatoria (`mnd8`).
**Edge cases handled:** valor vacío rechazado.
**Suspected defect:** el servidor no comprueba el rango: un valor manipulado (por ejemplo 9) llegaría al cálculo de RULE-006.
**Confidence:** Medium. Pregunta para el experto: «¿El servidor debe rechazar valores fuera de 1–5?».

### RULE-012: Alta de comentario: texto obligatorio, fecha del servidor, sin autor
**Category:** Validation
**Priority:** P1
**Source:** `WEB-INF/descr/enu21.descr:12-24`
**Plain English:** Un comentario necesita texto; se asocia al libro desde el que se abrió, se fecha con la hora del servidor y no guarda quién lo escribió. Después no se puede editar ni borrar.
**Specification:**
  Given el formulario de comentario (`page74`) abierto desde el libro 4
  When se envía con el texto vacío
  Then falla `mnd21` y se vuelve a mostrar el formulario
  When se envía «Muy útil»
  Then `cru8` crea el comentario con `addedOn` = ahora (`tmu5`), asociado al libro 4, y el número de comentarios (RULE-008) sube en 1
**Parameters:** campo `comment` obligatorio; clave del libro `fld28` `serverOnly`.
**Edge cases handled:** texto vacío; libro fijado por el servidor.
**Suspected defect:** `COMMENT` no tiene relación con el usuario, así que no se registra el autor; no hay ninguna unidad de edición ni de borrado de comentarios; el único límite de longitud es el CLOB de 10000.
**Confidence:** High.

### RULE-013: Ficha de libro: campos obligatorios e ISBN de 10 caracteres
**Category:** Validation
**Priority:** P0
**Source:** `WEB-INF/descr/enu3.descr:66-123`
**Plain English:** Al guardar un libro desde la administración son obligatorios el ISBN (exactamente 10 caracteres), la descripción, el título, el precio de lista, la portada, el idioma, las páginas, el año de publicación y la lista de autores; el descuento, «highlighted», la miniatura y la categoría no lo son.
**Specification:**
  Given el formulario «Book Information» (`page43`)
  When se envía el ISBN «978030640615» (12 caracteres)
  Then falla `vl2` (longitud igual a 10) y no se guarda
  When se envía el ISBN «0306406152» con todos los obligatorios y el descuento vacío
  Then se guarda
**Parameters:** longitud del ISBN = 10 (`eq`); obligatorios `mnd24`, `mnd23`, `mnd25`, `mnd28`, `mnd22`, `mnd29`, `mnd27`, `mnd26` y `mnd6`. El formulario de edición (`enu16.descr:56-107`) aplica lo mismo salvo la portada.
**Edge cases handled:** no se aceptan ISBN-13; precio y páginas sin rango; páginas y año son texto libre.
**Suspected defect:** 41 de los 60 libros de la semilla tienen un ISBN de 11 caracteres por un espacio final (`data.sql:128` y siguientes), así que no pasarían esta validación al editarlos; la migración debe normalizarlos. Un descuento vacío deja el libro sin precio (RULE-001).
**Confidence:** High. Pregunta para el experto: «¿Se aceptan ISBN-13 y debe validarse el dígito de control?».

### RULE-014: El esquema no exige ningún campo de negocio del libro
**Category:** Validation
**Priority:** P0
**Source:** `WEB-INF/descr/sql/structure.sql:34-50`
**Plain English:** En la base de datos solo el OID es obligatorio: no hay NOT NULL de negocio, ni ISBN único, ni comprobaciones de precio, descuento o valoración; toda la validación está en los formularios.
**Specification:**
  Given un libro con ISBN «0306406152»
  When se inserta otro libro con el mismo ISBN
  Then la base de datos lo acepta
  Given un precio de lista −5 o una valoración 9
  Then también se aceptan
**Parameters:** solo PK sobre OID y claves foráneas (libro → categoría, comentario → libro, reseña → libro, libro–autor, categoría → categoría padre).
**Edge cases handled:** ninguno.
**Suspected defect:** ISBN duplicados y libros sin título ni precio posibles por cualquier vía que no pase por el formulario (por ejemplo, la carga inicial).
**Confidence:** High. Pregunta para el destino: «¿ISBN único y precio ≥ 0 en el esquema?».

### RULE-015: Nombre de categoría obligatorio
**Category:** Validation
**Priority:** P1
**Source:** `WEB-INF/descr/enu7.descr:28-33`
**Plain English:** No se puede guardar una categoría sin nombre.
**Specification:**
  Given el formulario «Category Information» (`page5`)
  When se envía el nombre vacío
  Then falla `mnd14` (con mensaje propio) y no se guarda
**Parameters:** campo `name` obligatorio; padre y categorías similares opcionales.
**Edge cases handled:** no hay límite de longitud ni control de duplicados; `CATEGORY` es `varchar(255)` sin UNIQUE.
**Confidence:** High.

### RULE-016: Categoría padre: no puede ser ella misma, pero sí un descendiente
**Category:** Validation
**Priority:** P0
**Source:** `WEB-INF/descr/hinu2.descr:11-15`
**Plain English:** Al elegir la categoría padre se ofrecen todas las categorías, ordenadas por nombre, menos la que se edita; cada categoría tiene como mucho un padre, y no se impiden los ciclos.
**Specification:**
  Given la categoría 9 «Art», hija de 1 «Arts & Entertainment»
  When el administrador abre «Edit Parent»
  Then la lista ofrece todas las categorías salvo la 9 (`oid not in (9)`)
  Given una categoría X hija de 9
  When se elige X como padre de 9
  Then se acepta y se forma un ciclo 9 → X → 9
**Parameters:** se excluye la propia (`kcond19`); un único padre (columna `CATEGORY_OID`); las «similar categories» también excluyen la propia (`seu7`).
**Edge cases handled:** autopadre (no se ofrece); padre NULL (raíz). En la semilla hay 4 raíces (1, 2, 4, 7) y 10 subcategorías, y todos los libros están en subcategorías.
**Suspected defect:** se pueden crear ciclos; la portada (`hinu1`) lista las categorías en plano, sin usar la jerarquía.
**Confidence:** High (era Medium; comprobado en la aplicación el 2026-12-09: «Edit Parent» de la 9 ofrece las otras 13 categorías por nombre, y poner la 9 como padre de la 1 se guarda sin error y forma el ciclo 1 → 9 → 1). Pregunta para el experto: «¿Hay que impedir ciclos y limitar la profundidad a dos niveles?».

### RULE-017: Administración del catálogo solo para grupos con la vista sv3
**Category:** Validation
**Priority:** P0
**Source:** `WEB-INF/descr/_model.descr:12-17`
**Plain English:** La gestión de categorías, la búsqueda de libros, la gestión de libros y la de pedidos están en la vista protegida «Administration» (`sv3`); solo entran los usuarios cuyo grupo tiene asignada esa vista.
**Specification:**
  Given un usuario del grupo de clientes (vista `sv1`)
  When intenta abrir `page5`, `page1` o `page43`
  Then se le deniega el acceso y se le envía al login
  Given un usuario del grupo de administradores (vista `sv3`)
  Then entra
**Parameters:** relación usuario → grupo → vista (`_access.descr`); en la semilla, el grupo 1 tiene `sv1` y el grupo 2 tiene `sv3`. La vista pública `sv1` no está protegida.
**Edge cases handled:** acceso anónimo a `sv3`: pide login.
**Suspected defect:** las páginas y operaciones que se llaman desde la vista pública (`page4`, `page74`, `page68`, `page69`, `dlu17`) no comprueban permisos.
**Confidence:** High.

### RULE-018: Editar o borrar reseñas editoriales: solo el usuario con OID 2
**Category:** Validation
**Priority:** P0
**Source:** `WEB-INF/descr/page69.descr:73-73`
**Plain English:** En la lista de reseñas editoriales de un libro, los enlaces «Edit» y «Delete» solo los ve el usuario cuyo identificador es 2, escrito a mano en el modelo.
**Specification:**
  Given el usuario con OID 2 en «Editorial Reviews»
  Then ve «Edit» (`ln260`) y «Delete» (`ln261`, con confirmación)
  Given cualquier otro usuario o un visitante
  Then no los ve
**Parameters:** condición `cexpr21` `UserCtxParam == '2'`.
**Edge cases handled:** ninguno en el servidor: `dlu17` y `page68` tienen `CheckPermission=false`.
**Suspected defect:** la autorización depende de un OID concreto, no de un rol, y solo está en la interfaz; el formulario de reseña no tiene campos obligatorios.
**Confidence:** Medium. Pregunta para el experto: «¿Quién puede crear, editar y borrar reseñas (el rol Administrador) y qué campos son obligatorios?».

## Estado y ciclo de vida

### RULE-019: El carrito se crea al añadir el primer libro, uno por sesión
**Category:** Lifecycle
**Priority:** P0
**Source:** `WEB-INF/descr/inn11.descr:16-23`
**Plain English:** El carrito no existe hasta que se añade el primer libro; entonces se crea uno, con la fecha y hora de creación, y las altas siguientes lo reutilizan.
**Specification:**
  Given una sesión sin carrito
  When se añade el libro 11 con cantidad 1
  Then se crea un carrito con fecha = ahora (`tmu4` → `cru6`) y una línea asociada a él
  Given una sesión que ya tiene carrito
  When se añade el libro 15
  Then no se crea otro carrito y la línea nueva se asocia al existente («Cart Exists?» = sí → `ln27`)
**Parameters:** «Cart Exists?» es un IsNotNull sobre los OID que devuelve «Select Cart» (`seu19`, HQL `select a_cart.oid from Cart a_cart`). La HQL no tiene `where`, pero no lee todos los carritos: `session_vdb` es una única H2 en memoria para toda la JVM (`jdbc:h2:mem:session_vdb`, `session_vdb.hibernate.cfg.xml:11`) y Hibernate le aplica de forma implícita el filtro `ownerFilter` (`WROWNERID = :ownerId`, `Cart.hbm.xml:5-7,23`), que deja solo el carrito de la sesión. El OID sale de un `IncrementGenerator` común a todas las sesiones (`Cart.hbm.xml:10`).
**Edge cases handled:** sin carrito, se crea; con carrito, se reutiliza.
**Suspected defect:** dos altas simultáneas (doble clic) podrían crear dos carritos: no hay unicidad. El carrito no tiene atributo de estado.
**Confidence:** High.
**Revisión humana (2026-12-08, `abcb5-ua`):** comportamiento confirmado en la aplicación; se ha corregido el mecanismo de *Parameters*: antes decía «sin filtro porque la base es privada de la sesión». En la prueba, sesiones distintas recibieron los carritos 5, 7 y 8. Detalle en `docs/memoria.md` §2.3.

### RULE-020: Añadir un libro crea siempre una línea nueva con el precio del momento
**Category:** Lifecycle
**Priority:** P0
**Source:** `WEB-INF/descr/oln103.descr:17-17`
**Plain English:** Cada «Añadir al carrito» inserta una línea nueva con el título, la miniatura, el identificador del libro, la cantidad escrita y, como importe unitario, una copia del precio de venta en ese momento; si el libro ya estaba en el carrito, no se suma a la línea existente.
**Specification:**
  Given el libro 11 con precio de lista 70.35 y descuento 21.6 (precio de venta 55.1544)
  And un carrito con una línea del libro 11 y cantidad 1
  When se vuelve a añadir el libro 11 con cantidad 2
  Then el carrito tiene dos líneas del libro 11, (1 × 55.1544) y (2 × 55.1544)
  And si después cambia el descuento del libro, las dos líneas conservan 55.1544
**Parameters:** `oln103` copia `price` de `seu20` (precio de `BOOK_PRICE_VIEW`) en `cru7.att32` (`unitaryAmount`); `cru7` (`cru7.descr:8-17`) guarda además `product` (OID del libro como texto), `quantity`, `title` y `coverThumbnail`.
**Edge cases handled:** ninguno: nada comprueba si el libro ya está en el carrito.
**Suspected defect:** líneas duplicadas del mismo libro; importe unitario `double` sin escala; si el precio es NULL, la línea queda sin importe. Ojo: en Pedidos el importe usa el precio actual, no el congelado (ver «Frontera»).
**Confidence:** High.

### RULE-021: Botones «+» y «−»: ±1 y la línea se borra al llegar a 0
**Category:** Lifecycle
**Priority:** P0
**Source:** `WEB-INF/descr/groovy/addORremovefromcart.groovy:9-22`
**Plain English:** En el carrito, «+» suma 1 a la cantidad de una línea y «−» le resta 1; si el resultado no es mayor que 0, la línea se borra.
**Specification:**
  Given una línea con cantidad 3
  When se pulsa «+» (operación `add`, `ln20`)
  Then la cantidad pasa a 4 (`inn7` recibe un valor → `mfu6` lo guarda)
  Given una línea con cantidad 1
  When se pulsa «−» (operación `less`, `ln18`)
  Then el script devuelve null y la línea se borra (`kln9` → `dlu3`); se vuelve a `page2`
**Parameters:** paso 1; la línea se conserva si el nuevo valor es > 0; cualquier operación distinta de `add` resta; sin máximo.
**Edge cases handled:** al llegar a 0 se borra; al borrar la última línea, el carrito sigue existiendo (y su total sale vacío, RULE-005). Con cantidad negativa (RULE-009), incluso «+» borra la línea: −3 + 1 = −2.
**Suspected defect:** la cantidad de partida es la que se mostraba en la página (`data[].att56`), no la guardada, así que dos pestañas se pisan; el nodo se llama «Cart Is Empty?» pero comprueba la línea.
**Confidence:** High.

### RULE-022: El carrito vive en la sesión HTTP, no en el usuario
**Category:** Lifecycle
**Priority:** P0
**Source:** `WEB-INF/classes/datamodel.xml:82-89`
**Plain English:** El carrito y sus líneas están en una base en memoria (`session_vdb`) ligada a la sesión del navegador: no se asocian al usuario, no se guardan y desaparecen al caducar la sesión; cerrar sesión no los borra.
**Specification:**
  Given un visitante con 2 líneas en el carrito
  When inicia sesión en el mismo navegador
  Then conserva las 2 líneas (misma sesión HTTP)
  Given un usuario con 2 líneas
  When pulsa Logout
  Then la sesión HTTP no se invalida (`lou2.descr:5`, `lou4.descr:5`: `InvalidateSession=false`) y el carrito sigue en ese navegador
  Given cualquier carrito
  When caduca la sesión
  Then el carrito se pierde
**Parameters:** `duration="volatileSession"`, base `session_vdb`: una sola H2 en memoria compartida por toda la JVM (`session_vdb.hibernate.cfg.xml:11`), no una base por sesión. Cada carrito y cada línea llevan en `WROWNERID` el propietario, que es la sesión y no el usuario, y el filtro Hibernate `ownerFilter` (`WROWNERID = :ownerId`, `Cart.hbm.xml:5-7,23` y `CartItem.hbm.xml:5-7,24`) aísla los carritos de sesiones distintas. No hay ninguna relación carrito–usuario. La caducidad de la sesión no está configurada en `web.xml` (valor por defecto del contenedor).
**Edge cases handled:** visitante anónimo con carrito (posible si se llama a `page4` directamente, RULE-010).
**Suspected defect:** tras el Logout, la siguiente persona que use el navegador ve el carrito anterior.
**Confidence:** High (era Medium, cuando el efecto del Logout se deducía del runtime de WebRatio). Queda abierta la pregunta «¿El carrito debe asociarse al usuario?», que es una decisión de 004 y debe marcarse «Cambio intencionado».
**Revisión humana (2026-12-08, `abcb5-ua`):** comportamiento confirmado en la aplicación. Tras el Logout, el carrito y «My Cart» siguen visibles en ese navegador; el carrito de un visitante se conserva al iniciar sesión en la misma sesión HTTP, y una sesión nueva no ve los carritos de otras. Se ha corregido *Parameters*, que antes decía «la columna `WROWNERID` existe, pero ningún selector filtra por ella»; O09 de `docs/decisiones.md` ya lo describía bien. Detalle en `docs/memoria.md` §2.3.

### RULE-023: Reseña editorial: la fecha se reescribe al editar y el alta no la asocia al libro
**Category:** Lifecycle
**Priority:** P1
**Source:** `WEB-INF/descr/cru16.descr:11-14`
**Plain English:** Al crear una reseña editorial se guarda la fecha actual en «added on», y cada edición la vuelve a poner a la fecha actual; el alta desde la administración no rellena el libro, así que la reseña no aparece en ninguna ficha.
**Specification:**
  Given el administrador crea una reseña desde el libro 15
  When se guarda
  Then se crea la reseña con «added on» = ahora (`tmu6`) y sin libro (ningún enlace alimenta `cru16.rel20`)
  And el número de reseñas del libro 15 (RULE-008) no cambia
  Given una reseña existente
  When se edita
  Then «added on» pasa a la fecha de la edición (`oln94.descr:16`: `tmu3` → `mfu7.att49`)
**Parameters:** ninguno.
**Edge cases handled:** el borrado (`dlu17`) es físico y sin cascada.
**Suspected defect:** las reseñas creadas desde la administración quedan huérfanas; «added on» guarda en realidad la última modificación.
**Confidence:** Medium. Preguntas para el experto: «¿Una reseña creada desde la administración aparece en la ficha del libro?» y «¿“added on” debe conservar la fecha de alta?».

### RULE-024: Guardar categoría: modificar si llega la clave, crear si no
**Category:** Lifecycle
**Priority:** P1
**Source:** `WEB-INF/descr/inn4.descr:16-22`
**Plain English:** Si el formulario trae la clave de una categoría, se modifican su nombre, su padre y sus categorías similares; si no la trae, se crea una nueva con el padre indicado, o como raíz si no se indica.
**Specification:**
  Given la categoría 9 «Art» con padre 1
  When el administrador guarda el nombre «Fine Art» y el padre 1
  Then «Category Exists?» (`inn4`) = sí y `mfu4` cambia el nombre
  Given el formulario sin clave, con «Poetry» y padre 4
  Then `cru4` crea «Poetry» con padre 4
**Parameters:** `emptyStringAsNull=true`: una clave vacía cuenta como inexistente; si algo falla se va a `kocu1`.
**Edge cases handled:** clave vacía (crea).
**Suspected defect:** `mfu4` declara modificables los libros y las subcategorías sin recibir sus valores; no se sabe si los vacía. No hay control de nombres duplicados.
**Confidence:** Medium. Pregunta para el experto: «Tras renombrar una categoría, ¿conserva sus libros y subcategorías? ¿Dejar el padre vacío la convierte en raíz?».

### RULE-025: Baja de categoría: directa sin libros; con libros, reasignarlos antes
**Category:** Lifecycle
**Priority:** P0
**Source:** `WEB-INF/descr/switch6.descr:4-23`
**Plain English:** Una categoría sin libros propios se borra directamente; si tiene libros, se pide una categoría de destino y sus libros pasan a ella, pero el destino no es obligatorio: si no se elige ninguno, la categoría se borra igual y sus libros quedan sin categoría. En los dos casos, las subcategorías de la que se borra quedan sin padre (pasan a raíz).
**Specification:**
  Given la categoría 10 «Graphic Design» con 6 libros
  When el administrador la borra y elige la categoría 8 como destino
  Then los 6 libros pasan a la categoría 8 (`opm11`: `seu22` → `mfu9`), se desconectan sus subcategorías (`dcnu1`, «Delete Subcategories») y se borra (`dlu6`)
  Given la categoría 9 «Art» con 6 libros
  When el administrador la borra dejando el destino en «No selection»
  Then se borra sin ningún aviso y sus 6 libros quedan sin categoría
  Given la categoría raíz 7 «Nonfiction», con 0 libros y las subcategorías 23 y 24
  When el administrador la borra
  Then se borra directamente (caso «0» → `oln205` → `dlu14`) y 23 y 24 quedan sin padre
**Parameters:** el caso «0» usa el número de libros de RULE-007; el desplegable de destino (`sfld12`) ofrece todas las categorías menos la que se borra, más «No selection»; el formulario `enu17` declara la validación (`enu17.descr:17-19`), pero sin ninguna regla, así que el destino es opcional.
**Edge cases handled:** el destino puede ser cualquier otra categoría, también una subcategoría de la que se borra.
**Suspected defect:** borrar sin destino deja libros sin categoría, que ya no aparecen en ningún listado por categoría; borrar una categoría con subcategorías no falla, pero las convierte en raíces sin avisar. Las relaciones de `CATEGORY_RELATED_CATEGORY` tampoco impiden el borrado (la 9 tenía cuatro).
**Confidence:** High (era Medium; comprobado en la aplicación). Pregunta para el experto: «¿Debe exigirse el destino y debe impedirse borrar una categoría con subcategorías?».
**Revisión humana (2026-12-09, `aggg15`; comprobaciones hechas con Claude Code):** corregida. La tarjeta decía que el administrador «elige otra categoría de destino» y suponía que borrar una raíz con subcategorías fallaría por la clave foránea. En la aplicación, el destino es opcional, el borrado sin destino deja los 6 libros de «Art» sin categoría y borrar la raíz 7 deja 23 y 24 como raíces. También se corrige el ejemplo: `dcnu1` no separa la categoría de su padre, sino que desconecta sus subcategorías. Detalle en `docs/memoria.md` §2.3.

## Políticas

### RULE-026: Formato y redondeo de los importes mostrados
**Category:** Policy
**Priority:** P0
**Source:** `WEB-INF/descr/_i18n.descr:5-15`
**Plain English:** Los importes (precio de lista, precio de venta, importe unitario, importe de línea y total) se muestran en euros con dos decimales y separador de miles; el redondeo solo ocurre al mostrar, sobre el valor `double`.
**Specification:**
  Given un precio de venta de 63.075
  When se pinta con el patrón «€ #,##0.00»
  Then se muestra «€ 63.08»
  Given un total de 1234.5
  Then se muestra «€ 1,234.50»
**Parameters:** subtipo `currency` (`sbt1`) con patrón «€ #,##0.00»; locale `en_US` por defecto; los `float` genéricos usan «#0.###». El modo de redondeo es el de Java/JSTL por defecto (HALF_EVEN) sobre el valor binario.
**Edge cases handled:** un valor NULL se muestra vacío.
**Suspected defect:** el descuento, que es un porcentaje, también se pinta como moneda: 11.1 aparece como «€ 11.10» (`page21.jsp:491`); redondear solo al mostrar descuadra líneas y total (RULE-005).
**Confidence:** Medium — el modo de redondeo depende del runtime. Pregunta para el experto: «¿Se redondea cada línea a 2 decimales (HALF_UP) y se suman ya redondeadas, o solo el total? ¿El descuento se muestra como porcentaje?».

### RULE-027: Búsqueda de libros por título, ISBN y autores
**Category:** Policy
**Priority:** P1
**Source:** `WEB-INF/descr/pwu3.descr:9-19`
**Plain English:** La búsqueda encuentra los libros cuyo título, ISBN o lista de autores contiene el texto escrito, sin distinguir mayúsculas; combina los criterios con AND, ignora los vacíos y, si todos están vacíos, devuelve el catálogo entero.
**Specification:**
  Given el libro «The Lost Painting: The Quest for a Caravaggio Masterpiece»
  When se busca el título «caravaggio» con los demás criterios vacíos
  Then aparece (`upper(title) like upper('%caravaggio%')`; los vacíos se sustituyen por `1 = 1`)
  When se busca el título «caravaggio» y el ISBN «0471»
  Then no aparece (los criterios se combinan con AND)
**Parameters:** `%` delante y detrás; varios valores de un mismo criterio se combinan con OR; `allImplied=true`; páginas de 10 (RULE-030). La búsqueda de `pwu15` (`pwu15.descr:9-20`) es igual.
**Edge cases handled:** criterios vacíos ignorados; sin distinción de mayúsculas.
**Suspected defect:** los caracteres `%` y `_` que escribe el usuario actúan como comodines; la búsqueda solo existe en la vista de administración (`sv3`): el cliente no tiene buscador.
**Confidence:** High. Pregunta para el experto: «¿El catálogo público necesita búsqueda (001 la incluye) y con estos mismos criterios?».

### RULE-028: Libros destacados en la portada
**Category:** Policy
**Priority:** P2
**Source:** `WEB-INF/descr/pwu7.descr:9-19`
**Plain English:** El bloque «Highlighted Books» de la portada muestra solo los libros marcados como destacados, ordenados por título.
**Specification:**
  Given 60 libros, de los que 6 están destacados (11, 15, 18, 22, 26 y 30 en la semilla)
  When un visitante abre la portada
  Then ve esos 6 títulos en orden alfabético
**Parameters:** `highlighted in (true)`; orden `title asc`; el bloque se muestra si `showhighlighted == "true"`, que es el valor por defecto (`page14.descr:119-133`).
**Edge cases handled:** `highlighted` NULL no se muestra; la marca se edita en la ficha de administración.
**Confidence:** High.

### RULE-029: El enlace «My Cart» solo aparece si el carrito tiene líneas
**Category:** Policy
**Priority:** P2
**Source:** `WEB-INF/descr/page21.descr:160-166`
**Plain English:** En la portada y en la ficha del libro, el enlace «My Cart» solo se muestra cuando el carrito tiene al menos una línea.
**Specification:**
  Given un carrito con 0 líneas, o ningún carrito
  When se pinta la ficha del libro
  Then no aparece «My Cart»
  Given un carrito con 1 línea
  Then aparece
**Parameters:** `cartvisibility` = número de líneas (`seu13`); condición `cexpr6` `cartvisibility != 0`. En la portada, igual con `seu15` y `cexpr4` (`page14.descr:127-134`).
**Edge cases handled:** carrito vacío y carrito inexistente se tratan igual.
**Confidence:** High.

### RULE-030: Tamaño de página de cada listado
**Category:** Policy
**Priority:** P2
**Source:** `WEB-INF/descr/pwu3.descr:5-5`
**Plain English:** Cada listado pagina con un tamaño de bloque fijo y una ventana de enlaces de página; algunos no paginan.
**Specification:**
  Given una búsqueda que devuelve 25 libros
  When se muestran los resultados
  Then aparecen 10 por página (10 + 10 + 5) con una ventana de 2 enlaces
**Parameters:** búsqueda `pwu3` y `pwu15`: 10/2; libros de una categoría `pwu8`: 20/2; comentarios `pwu5`: 10/5; autores `pwu6`: 3/5; reseñas `pwu16`: 5/5; categorías de la portada `hinu1`: 20/2. Sin paginar: `pwu4`, `pwu7`, `pwu10` (carrito), `pwu11`, `pwu14`, `hinu2`, `hinu3`.
**Edge cases handled:** ninguno explícito.
**Confidence:** Medium. Pregunta para el experto: «`pwu8` (20 por página) y `pwu11` (sin paginar) listan los libros de una categoría: ¿cuál es el del catálogo público y qué tamaño se quiere?».

### RULE-031: Orden por defecto de los listados
**Category:** Policy
**Priority:** P2
**Source:** `WEB-INF/descr/pwu10.descr:17-30`
**Plain English:** Cada listado tiene un orden fijo por defecto y unas columnas por las que el usuario puede reordenar.
**Specification:**
  Given un carrito con líneas añadidas en el orden A, B, C
  When se muestra «My Books»
  Then aparecen en orden A, B, C (por `oid` ascendente, es decir, por orden de alta)
  And se puede reordenar por importe unitario, importe de línea, producto, cantidad o título
**Parameters:** carrito: `oid` ascendente; búsqueda `pwu3`: primer criterio ISBN ascendente; categorías (`hinu1`, `pwu4`, `hinu2`, `hinu3`): nombre ascendente; destacados: título ascendente (RULE-028).
**Edge cases handled:** ninguno.
**Confidence:** Medium. Pregunta para el experto: «En la búsqueda, ¿el orden por defecto debe ser el ISBN o el título?».

## Frontera con otros módulos (no se extraen como reglas)

- **Pedidos — importe con precio actual.** El importe de una línea de pedido es el precio de venta *actual*
  por la cantidad (`WEB-INF/descr/sql/structure.sql:237-240`), y el total del pedido es su suma
  (`structure.sql:244-249`). Al contrario que el carrito (RULE-020), no conserva el precio del momento: un
  cambio de descuento cambia los pedidos ya hechos. Afecta a la frontera Carrito → Pedidos.
- **Pedidos — vaciado del carrito.** Al confirmar el pedido (`opg6`, desde `page2`), `dlu4` borra todas las
  líneas y `dlu5` borra el carrito. Es la última transición del carrito.
- **Identidad.** El carrito de visitante y su combinación al iniciar sesión (004) no existen en el legacy:
  ver RULE-010 y RULE-022.

## Texto con forma de instrucción

Ninguno. Las tres lentes revisaron los descriptores, los scripts Groovy, los comentarios XML y `data.sql`;
las únicas coincidencias de palabras como «instructions» son descripciones de libros en `data.sql`.

## Rules requiring SME confirmation

Reglas con confianza Medium o Low y su pregunta. Las P0 se comprueban además en `http://localhost:8088`.

| Regla | Prioridad | Pregunta |
|---|---|---|
| RULE-003 | P1 | Con lista 30 y descuento 11.1, ¿qué muestra «saving» al pulsar Compute Saving: 3.33, 26.67, vacío o un error? |
| RULE-006 | P1 | Con valoración 4 y voto 1, ¿qué guarda el legacy: 2, 3 o error? ¿La regla deseada es la media de todos los votos, con un voto por usuario? |
| RULE-009 | P0 | ¿La cantidad mínima es 1 y hay un máximo por línea? (Que hoy se aceptan 0 y −3 está comprobado en la aplicación, 2026-12-09.) |
| RULE-010 | P0 | ¿Hay que exigir sesión en el servidor para añadir al carrito, comentar y valorar? ¿Un visitante recibe `UserCtxParam = '0'`? |
| RULE-011 | P1 | ¿El servidor debe rechazar valoraciones fuera de 1–5? |
| RULE-016 | P0 | ¿Hay que impedir ciclos en la jerarquía y limitarla a dos niveles? (Que hoy se pueden crear está comprobado en la aplicación, 2026-12-09.) |
| RULE-018 | P0 | ¿Quién puede crear, editar y borrar reseñas, y qué campos son obligatorios? |
| RULE-022 | P0 | ¿Debe asociarse el carrito al usuario (004)? (Que sigue visible tras el Logout está comprobado en la aplicación, 2026-12-08.) |
| RULE-023 | P1 | ¿Una reseña creada desde la administración aparece en la ficha del libro? ¿«added on» debe conservar la fecha de alta? |
| RULE-024 | P1 | Tras renombrar una categoría, ¿conserva sus libros y subcategorías? ¿Dejar el padre vacío la convierte en raíz? |
| RULE-025 | P0 | ¿Debe exigirse la categoría de destino y debe impedirse borrar una categoría con subcategorías? (Comprobado en la aplicación, 2026-12-09: hoy el destino es opcional y las subcategorías pasan a raíz.) |
| RULE-026 | P0 | ¿Se redondea cada línea a 2 decimales (HALF_UP) y se suman ya redondeadas, o solo el total? ¿El descuento se muestra como porcentaje? |
| RULE-030 | P2 | ¿Qué listado de libros por categoría es el público y con qué tamaño de página? |
| RULE-031 | P2 | En la búsqueda, ¿el orden por defecto es el ISBN o el título? |

Además, con confianza High pero con pregunta abierta: RULE-001 (rango del descuento y redondeo), RULE-002
(mostrar el ahorro), RULE-007 (contar libros de subcategorías), RULE-013 (ISBN-13), RULE-014 (ISBN único y
precio ≥ 0 en el esquema) y RULE-027 (búsqueda en el catálogo público).
