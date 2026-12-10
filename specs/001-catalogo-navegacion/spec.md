# Feature Specification: Catálogo · navegación, categorías y búsqueda

**Feature Branch**: `001-catalogo-navegacion`

**Created**: 2026-12-10

**Status**: Draft

**Input**: User description: "Número 001, nombre corto catalogo-navegacion. Especificación 001 · Catálogo:
navegación, categorías y búsqueda (issue #2, responsable aggg15, revisa abcb5-ua). Alcance según
docs/agrupamiento.md: inicio, libros destacados, categorías con jerarquía padre/hija y categorías
relacionadas, listado de libros por categoría y búsqueda. Incluye el esqueleto común (backend, frontend,
compose) y la migración Flyway del catálogo (rango V1–V9), pero la especificación describe solo qué y por
qué. Entradas: analysis/BookStore/BUSINESS_RULES.md (reglas de Catálogo: P0 RULE-016, RULE-017, RULE-025;
además RULE-007, RULE-015, RULE-024, RULE-027, RULE-028, RULE-030, RULE-031), flujos de
analysis/BookStore/topology.json, docs/decisiones.md (O04, O05, P01, P06, P07) y docs/memoria.md §2.3
(revisión de las P0). Cada FR cita su RULE; los cambios deliberados respecto al legacy se marcan «Cambio
intencionado»."

## Contexto

En el legacy, el catálogo público se reparte en dos pantallas. Esta especificación conserva lo que
funciona y cambia a propósito lo que impide a un visitante orientarse.

- **Portada** (`page14`): muestra las categorías en una lista plana, el bloque «Highlighted Books» y,
  al elegir una categoría, sus libros.
- **Página de categoría** (`page16`): muestra sus categorías relacionadas y sus libros.

Lo que se cambia a propósito:

- la lista plana de categorías (O04);
- que las categorías raíz salgan vacías;
- que la búsqueda solo exista en la administración (O05).

Fuentes: `analysis/BookStore/BUSINESS_RULES.md`, `analysis/BookStore/topology.json`, `docs/decisiones.md`
y la revisión de las reglas P0 en `docs/memoria.md` §2.3. Los ejemplos usan los datos iniciales del
legacy (`WEB-INF/descr/sql/data.sql`). Los comportamientos marcados «comprobado» se han visto en el
legacy en ejecución el 2026-12-09 y el 2026-12-10.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Recorrer el catálogo por categorías desde la portada (Priority: P1)

Un visitante, sin iniciar sesión, abre la tienda y ve las categorías organizadas por niveles, como
categorías principales y sus subcategorías. Elige una y ve sus libros, de uno en uno o por páginas, y
desde cada libro puede ir a su ficha.

**Why this priority**: es la forma principal de descubrir libros, y sin ella no hay catálogo público. Es
también la base que usan la ficha (002) y el carrito (003 y 004).

**Independent Test**: con los datos del legacy cargados, abrir la portada, elegir «Arts &
Entertainment» → «Art» y comprobar que aparecen sus 6 libros por título, sin haber iniciado sesión.

**Acceptance Scenarios**:

1. **Given** los datos iniciales del legacy (4 categorías raíz y 10 subcategorías), **When** un
   visitante abre la portada, **Then** ve las 4 categorías raíz (Arts & Entertainment, Business &
   Technology, Fiction y Nonfiction) por orden alfabético y, dentro de cada una, sus subcategorías
   también por orden alfabético.
   - Ejemplo: Arts & Entertainment → Architecture, Art, Graphic Design.
2. **Given** la subcategoría 9 «Art», con 6 libros, **When** el visitante la elige, **Then** ve esos 6
   libros ordenados por título: «Collage Unleashed», «Graphic Artists Guild Handbook : Pricing & Ethical
   Guidelines», «Persepolis 2: The Story of a Return», «Picasso & Lump: A Dachshund's Odyssey», «The
   Creative License : Giving Yourself Permission to be the Artist You Truly Are» y «The Lost Painting:
   The Quest for a Caravaggio Masterpiece» (comprobado).
3. **Given** la categoría raíz 1 «Arts & Entertainment», que no tiene libros propios, **When** el
   visitante la elige, **Then** ve sus subcategorías y los libros de todas ellas, ordenados por título.
   El legacy muestra «There are no books yet» (comprobado).
4. **Given** una categoría con más de 20 libros, **When** el visitante la abre, **Then** ve 20 libros
   por página y puede ir a las páginas siguientes y anteriores.
5. **Given** la lista de libros de una categoría, **When** el visitante elige un libro, **Then** llega
   a la ficha de ese libro (su contenido lo define 002).

---

### User Story 2 - Ver los libros destacados en la portada (Priority: P2)

El visitante ve en la portada un bloque con los libros que la tienda quiere destacar.

**Why this priority**: es el escaparate de la tienda y es fácil de verificar, pero sin él el catálogo
sigue siendo útil.

**Independent Test**: abrir la portada y comparar el bloque de destacados con el del legacy.

**Acceptance Scenarios**:

1. **Given** 60 libros, de los que 6 están marcados como destacados (OID 11, 15, 18, 22, 26 y 30),
   **When** un visitante abre la portada, **Then** el bloque muestra solo esos 6, ordenados por título:
   «Agile Web Development with Rails : A Pragmatic Guide», «An Affair with a House», «Angels Fall»,
   «Collage Unleashed», «In the Pink: Dorothy Draper: Americas Most Fabulous Decorator» y «The Adsense
   Code: What Google Never Told You About Making Money With Adsense» (comprobado).
2. **Given** un libro sin la marca de destacado, o con la marca sin valor, **When** se abre la
   portada, **Then** no aparece en el bloque.
3. **Given** que ningún libro está destacado, **When** se abre la portada, **Then** el bloque no se
   muestra y el resto de la portada funciona igual.

---

### User Story 3 - Descubrir categorías relacionadas (Priority: P2)

En la página de una categoría, el visitante ve otras categorías relacionadas con ella y puede ir a
ellas.

**Why this priority**: amplía la navegación sin búsqueda, y es un comportamiento del legacy que hay que
conservar, aunque no es imprescindible para el primer recorrido.

**Independent Test**: abrir la categoría «Art» y comprobar sus tres categorías relacionadas.

**Acceptance Scenarios**:

1. **Given** las relaciones de los datos iniciales, **When** el visitante abre la categoría 9 «Art»,
   **Then** ve como relacionadas, por orden alfabético, «Architecture», «Graphic Design» e «History»
   (comprobado).
2. **Given** la categoría 4 «Fiction», **When** el visitante la abre, **Then** ve como relacionadas
   «Literature & Fiction», «Mystery & Thrillers» y «Romance» (comprobado).
3. **Given** una categoría sin relaciones, como la 1 «Arts & Entertainment», **When** el visitante la
   abre, **Then** no se muestra el bloque de relacionadas, y no aparece vacío.

---

### User Story 4 - Buscar libros desde el catálogo público (Priority: P2)

El visitante escribe un texto y encuentra los libros cuyo título, ISBN o autores lo contienen.

**Why this priority**: con 60 libros se puede navegar sin buscar, pero la búsqueda está en el alcance
acordado de 001 y resuelve la carencia O05. Es un cambio intencionado respecto al legacy.

**Independent Test**: buscar «caravaggio» desde la portada, sin sesión, y obtener «The Lost Painting:
The Quest for a Caravaggio Masterpiece».

**Acceptance Scenarios**:

1. **Given** el catálogo inicial, **When** un visitante busca «caravaggio», **Then** obtiene «The Lost
   Painting: The Quest for a Caravaggio Masterpiece». No se distingue entre mayúsculas y minúsculas.
2. **Given** el catálogo inicial, **When** busca el comienzo de un ISBN, como «0471» (presente, por
   ejemplo, en «0471241091»), **Then** obtiene los libros cuyo ISBN lo contiene.
3. **Given** el catálogo inicial, **When** busca el nombre de un autor, como «McMorrough», **Then**
   obtiene sus libros.
4. **Given** un texto que no aparece en ningún libro, **When** se busca, **Then** se muestra un mensaje
   claro de que no hay resultados.
5. **Given** un texto con «%» o «_», **When** se busca, **Then** esos caracteres se buscan tal cual y
   no actúan como comodines.
6. **Given** una búsqueda con más de 10 resultados, **When** se muestran, **Then** aparecen 10 por
   página, ordenados por título.

---

### Edge Cases

- **Categoría inexistente:** si se pide una categoría que no existe (por ejemplo, por un enlace
  antiguo), se muestra un mensaje de «no encontrada» y una forma de volver a la portada. No se muestra
  una lista vacía.
- **Subcategoría sin libros:** se muestra «No hay libros en esta categoría todavía» y sus categorías
  relacionadas, si las tiene.
- **Categoría raíz sin subcategorías ni libros:** se muestra como categoría vacía, con el mismo
  mensaje.
- **Libro sin categoría:** puede pasar con datos heredados de la baja de categorías (RULE-025). No
  aparece en ningún listado por categoría, pero sí en la búsqueda y en destacados si está marcado.
- **Búsqueda vacía o solo con espacios:** devuelve todo el catálogo paginado, como el legacy
  (RULE-027). Los espacios al principio y al final del texto se ignoran.
- **ISBN guardados con espacio final:** 41 de los 60 ISBN del legacy lo tienen (RULE-013). Una
  búsqueda por ISBN los encuentra igual, porque se normalizan al cargar los datos.
- **Fallo del servicio:** si no se puede cargar una lista, se muestra un mensaje de error comprensible
  y la opción de reintentar, nunca una página en blanco ni detalles técnicos.

## Requirements *(mandatory)*

### Functional Requirements

**Portada y jerarquía de categorías**

- **FR-001**: La portada DEBE mostrar las categorías como jerarquía, cada categoría raíz con sus
  subcategorías, y en cada nivel por orden alfabético de nombre (RULE-031, RULE-016).
  - **Cambio intencionado:** el legacy muestra una lista plana de las 14 categorías, mezclando niveles,
    en bloques de 20 (O04, RULE-030 para `hinu1`).
  - *Motivo:* el reparto acordado incluye la jerarquía padre/hija, y los datos ya la tienen: con una
    lista plana, el visitante no sabe qué categorías agrupan a otras.
- **FR-002**: La portada DEBE mostrar un bloque con los libros marcados como destacados, y solo esos,
  ordenados por título. Un libro sin marca o con la marca sin valor no aparece. Si no hay ninguno, el
  bloque no se muestra (RULE-028, conservada).

**Libros de una categoría**

- **FR-003**: Al elegir una subcategoría, el sistema DEBE mostrar los libros asignados a ella,
  ordenados por título, en páginas de 20 y con navegación entre páginas (RULE-030 para `pwu8`,
  RULE-031; conservada).
- **FR-004**: Al elegir una categoría raíz, el sistema DEBE mostrar sus subcategorías y los libros de
  todas ellas juntos, ordenados por título y con la misma paginación que FR-003 (RULE-007).
  - **Cambio intencionado:** en el legacy, los libros solo cuelgan de subcategorías y cada categoría
    cuenta solo sus libros directos (RULE-007), así que una raíz muestra «There are no books yet».
  - *Motivo:* una categoría principal vacía rompe la navegación.
- **FR-005**: Cada libro de un listado (por categoría, destacados o búsqueda) DEBE mostrar al menos su
  título y llevar a su ficha (002).
- **FR-006**: La página de una categoría DEBE mostrar sus categorías relacionadas, por orden
  alfabético, como enlaces a cada una. Si no tiene ninguna, el bloque no aparece.
  - La relación es dirigida: se muestran las que la categoría tiene registradas como relacionadas.
  - Conservada. Sin regla extraída: es el comportamiento de `hinu3` en `page16`, comprobado en la
    aplicación. Hay que añadirlo a la trazabilidad como comportamiento sin RULE.

**Búsqueda**

- **FR-007**: Cualquier visitante DEBE poder buscar libros desde el catálogo público, sin iniciar
  sesión (RULE-027).
  - **Cambio intencionado:** en el legacy la búsqueda solo existe en la vista de administración (O05).
  - *Motivo:* la tienda es pública y la búsqueda está en el alcance acordado de 001.
- **FR-008**: La búsqueda DEBE encontrar los libros cuyo título, ISBN o lista de autores contiene el
  texto escrito, sin distinguir mayúsculas, ignorando los espacios al principio y al final. Si el texto
  queda vacío, devuelve todo el catálogo (RULE-027).
  - **Cambio intencionado:** el legacy usa tres campos separados combinados con AND; aquí hay un único
    texto que coincide si aparece en cualquiera de los tres.
  - *Motivo:* es el buscador habitual de una tienda pública. El criterio de coincidencia (contiene, sin
    distinguir mayúsculas) se conserva.
- **FR-009**: Los caracteres «%» y «_» del texto buscado DEBEN tratarse como texto literal (RULE-027).
  - **Cambio intencionado:** corrige el defecto de la tarjeta, donde actúan como comodines (SEC-020).
- **FR-010**: Los resultados DEBEN mostrarse en páginas de 10 (RULE-030 para `pwu3`, conservada),
  ordenados por título (RULE-031).
  - **Cambio intencionado:** el legacy ordena la búsqueda por ISBN.
  - *Motivo:* el resto de listados públicos se ordenan por título, y un visitante no conoce los ISBN.
- **FR-011**: Si una búsqueda no da resultados, el sistema DEBE decirlo explícitamente.

**Datos del catálogo**

- **FR-012**: El catálogo DEBE contener los datos del legacy: 60 libros, 14 categorías con su
  jerarquía (4 raíces y 10 subcategorías), los autores y su relación con los libros, las 23 relaciones
  entre categorías y la marca de destacado.
- **FR-013**: Los ISBN DEBEN guardarse sin espacios al principio ni al final (RULE-013: 41 de los 60
  ISBN del legacy tienen un espacio final).
  - **Cambio intencionado:** normalización de datos, documentada en la carga.
- **FR-014**: La jerarquía de categorías DEBE ser válida: cada categoría tiene como mucho un padre, no
  puede ser su propio padre y no puede haber ciclos. Ningún dato del catálogo que rompa estas
  condiciones se acepta (RULE-016).
  - **Cambio intencionado:** el legacy impide que una categoría sea su propio padre, pero permite
    ciclos. Se comprobó en la aplicación el ciclo 1 → 9 → 1 (`docs/memoria.md` §2.3).

**Mantenimiento del catálogo (fuera de alcance)**

- **FR-015**: El catálogo DEBE ser de solo lectura para cualquier visitante o usuario. Ninguna
  operación disponible permite crear, modificar ni borrar libros, categorías, autores o relaciones, y
  cualquier intento se rechaza (RULE-017).
  - En el legacy solo el grupo con la vista de administración modifica el catálogo. Aquí la
    administración no se implementa, así que nadie puede modificarlo desde la aplicación.
- **FR-016**: La baja de categorías y el alta y edición de categorías quedan fuera del alcance de 001
  (RULE-025, RULE-024 y RULE-015).
  - RULE-025 se registra en la trazabilidad como **Descartada (fuera de alcance: Administración)**.
  - Sus defectos comprobados se conservan en `docs/memoria.md` §2.3 para una futura especificación de
    Administración: el destino de los libros es opcional y las subcategorías quedan huérfanas.

**Calidad de la experiencia**

- **FR-017**: Cada pantalla del catálogo DEBE indicar de forma explícita cuándo está cargando, cuándo
  hay un error y cuándo no hay resultados. Los errores se muestran con un mensaje comprensible y sin
  detalles técnicos.
- **FR-018**: Toda la navegación del catálogo DEBE poder hacerse solo con el teclado y DEBE poder
  usarse en pantallas de móvil, tableta y escritorio.

### Key Entities *(include if feature involves data)*

- **Libro**: lo que se vende. Para 001 importan:
  - título;
  - ISBN normalizado;
  - autores;
  - la categoría a la que pertenece (como mucho una, y siempre una subcategoría en los datos
    iniciales);
  - la marca de destacado.

  El precio, la descripción y el resto de su ficha son de 002.
- **Categoría**: agrupa libros. Tiene:
  - un nombre;
  - un padre opcional (sin padre, es raíz);
  - sus subcategorías;
  - un conjunto de categorías relacionadas.
- **Autor**: persona que firma uno o varios libros. Un libro puede tener varios autores.
- **Relación entre categorías**: vínculo dirigido «A está relacionada con B», que se muestra en la
  página de A.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Desde la portada, un visitante llega a la lista de libros de cualquier subcategoría en
  2 selecciones como máximo (categoría raíz y subcategoría).
- **SC-002**: Después de cargar los datos están el 100 % de los libros (60), las categorías (14) y
  las relaciones entre categorías (23) del legacy, y ningún ISBN tiene espacios al principio ni al
  final.
- **SC-003**: Para los datos iniciales, el bloque de destacados y la lista de libros de cada
  subcategoría muestran los mismos títulos y en el mismo orden que el legacy en ejecución.
- **SC-004**: Ninguna categoría raíz con subcategorías se muestra vacía. En el legacy se muestran
  vacías las 4.
- **SC-005**: Las búsquedas de los escenarios de aceptación devuelven exactamente los libros esperados,
  y los resultados aparecen en menos de 1 segundo con el catálogo inicial.
- **SC-006**: Cero operaciones de modificación del catálogo al alcance de un visitante o usuario
  (FR-015).
- **SC-007**: Cada regla P0 de Catálogo citada aquí (RULE-016, RULE-017, RULE-025) tiene estado en
  `docs/trazabilidad.md`, y las que no están descartadas tienen una prueba automática que las nombra.
- **SC-008**: Los recorridos de portada, categoría y búsqueda se pueden completar solo con el teclado,
  y en anchos de móvil, tableta y escritorio sin desplazamiento horizontal.

## Assumptions

- **Alcance de la Administración:** no se implementa (`CLAUDE.md`). Por eso RULE-017 se cumple con un
  catálogo de solo lectura (FR-015), RULE-016 como condición de validez de los datos (FR-014) y
  RULE-025, RULE-024 y RULE-015 quedan fuera de alcance (FR-016). Si el grupo decide incluir alguna
  operación de mantenimiento, se reabre con `/speckit-clarify`.
- **Identidad:** iniciar sesión, registrarse y el bloque «Login» de la portada del legacy no son de
  001 (Identidad no se moderniza; la pieza mínima es de 004). El catálogo funciona igual con sesión y
  sin ella.
- **Ficha del libro:** su contenido es de 002. 001 solo garantiza que cada listado lleva a ella.
- **Contenido de los listados:** los listados muestran el título del libro, como el legacy. Que
  muestren además el precio o la portada se decide en 002 o con `/speckit-clarify`, una vez cerrado
  P04.
- **Recuento de libros (RULE-007):** el número de libros por categoría solo aparece en la
  administración del legacy. 001 no lo muestra; solo lo usa para que una raíz incluya los libros de sus
  subcategorías (FR-004).
- **Tienda pública e indexable (P01):** el catálogo es público y sus páginas deberían poder indexarse.
  La tecnología que lo garantiza se decide en el plan.
- **Base común:** 001 también aporta la base técnica común que usan 002–004 (aplicación, interfaz,
  despliegue y carga inicial del catálogo). Según el reparto acordado en la PR #17
  (`docs/agrupamiento.md`), la interfaz base, el despliegue y el primer recorrido automático los
  hace `abcb5-ua` en `001-base-frontend`; el resto, `aggg15`. Cómo se construye, las versiones
  exactas (P07) y el entorno de despliegue (P06) se deciden en el plan, no aquí.
- **Volumen:** el catálogo tiene el tamaño del legacy (60 libros, 14 categorías). El criterio de tiempo
  de SC-005 se refiere a ese volumen.
