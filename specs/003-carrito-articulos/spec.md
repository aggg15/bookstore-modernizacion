# Feature Specification: Carrito · artículos e importes

**Feature Branch**: `003-carrito-articulos`

**Created**: 2026-12-10

**Status**: Draft

**Input**: User description: "Especificación 003 · Carrito: artículos e importes (issue #4, responsable
aggg15, revisa abcb5-ua). Añadir libros al carrito, modificar cantidades (incluidos «+» y «−»), quitar
artículos, importes de cada línea y total calculados en el servidor. La persistencia del carrito, la
expiración y la combinación al iniciar sesión son de 004."

**Fuentes**:

- `analysis/BookStore/BUSINESS_RULES.md`: P0 RULE-004, RULE-005, RULE-009, RULE-010, RULE-019,
  RULE-020, RULE-021, RULE-022 y RULE-026; además RULE-001, RULE-029 y RULE-031.
- `docs/memoria.md` §2.3: revisión humana de las P0 de 003, comprobadas en la aplicación (8088).
- `docs/decisiones.md`: D06 (P04, importes) y D08 (errores); O06, O07 y O08.
- Contrato de 001: `specs/001-catalogo-navegacion/contracts/catalogo.openapi.yaml` (precio de venta).

## Clarifications

### Session 2026-12-10

Decididas por `aggg15` al redactar la especificación, porque eran las dos preguntas abiertas de la
revisión de las P0 (`docs/memoria.md` §2.3):

- Q: ¿Cuál es la cantidad máxima de un mismo libro en una línea? → A: 99. El mínimo es 1 (FR-003).
- Q: Si un libro ya está en el carrito y se vuelve a añadir, ¿qué pasa? → A: Se suma a su línea, que
  conserva su importe unitario (FR-005).

Sesión de `/speckit-clarify`:

- Q: Hasta que llegue 004, ¿el carrito debe sobrevivir a que el visitante cierre el navegador o a que
  se reinicie el servidor? → A: Sobrevive a los reinicios del servidor, porque la tienda lo guarda, y
  sigue ligado a la sesión del navegador. El identificador de visitante que sobrevive a cerrar el
  navegador, la caducidad y la combinación siguen siendo de 004, según el reparto acordado (FR-013).
- Q: Al pulsar «Añadir al carrito» en la ficha, ¿cómo se indica la cantidad? → A: Con un campo en la
  propia ficha que empieza en 1. Se añade sin salir de la ficha y se confirma con un enlace a «Mi
  carrito» (FR-001).
- Q: ¿Qué cuenta el número que acompaña a «Mi carrito»? → A: Las unidades, es decir, la suma de las
  cantidades. Con el libro 1 × 2 y el libro 2 × 1 muestra 3 (FR-017).
- Q: ¿Cuántos libros distintos (líneas) puede tener un carrito como máximo? → A: 50 (FR-016).

## Alcance

- **Dentro:** el carrito del visitante actual. Incluye:
  - añadir un libro con una cantidad;
  - ver las líneas, sus importes y el total;
  - cambiar la cantidad con «+», con «−» o escribiéndola;
  - quitar una línea;
  - el enlace «Mi carrito».
- **Fuera (004, `abcb5-ua`):**
  - conservar el carrito cuando se cierra el navegador (identificador de visitante duradero);
  - asociarlo a un usuario;
  - su caducidad;
  - combinarlo al iniciar sesión;
  - la identidad mínima que eso necesita.

  003 ya guarda el carrito en la tienda (FR-013). 004 solo cambia a quién pertenece y cuánto dura,
  sin rehacer cómo se guarda.
- **Fuera del proyecto:** confirmar el pedido (Pedidos no se moderniza; P02). El vaciado del carrito al
  confirmar (frontera Carrito → Pedidos) no se implementa.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Añadir un libro al carrito y ver su importe (Priority: P1)

Un visitante, desde la ficha de un libro (002), lo añade a su carrito con una cantidad. Luego abre
«Mi carrito» y ve la línea con su importe unitario, la cantidad, el importe de la línea y el total.

**Why this priority**: es el núcleo del módulo Carrito y la razón de ser de las demás historias. Sin
ella no hay nada que modificar ni que sumar.

**Independent Test**: añadir el libro 1 con cantidad 2 a un carrito vacío y comprobar una línea de
26,67 € × 2 = 53,34 € y un total de 53,34 €.

**Acceptance Scenarios**:

1. **Given** un visitante sin carrito, **When** añade el libro 1 (precio de lista 30,00 € y descuento
   11,1 %) con cantidad 2, **Then** se crea su carrito y tiene una línea con importe unitario 26,67 €,
   cantidad 2 e importe de línea 53,34 €; el total es 53,34 € (RULE-019, RULE-020, RULE-004, RULE-005).
2. **Given** ese carrito, **When** añade el libro 2 (145,00 € y 56,5 %) con cantidad 1, **Then** el
   carrito tiene dos líneas, el libro 2 a 63,08 €, y el total es 116,42 €. Es el mismo total que
   muestra el legacy, ahora calculado sobre importes ya redondeados (D06).
3. **Given** el libro 11 (70,35 € y 21,6 %, precio de venta exacto 55,1544 €), **When** se añade con
   cantidad 2, **Then** el importe unitario es 55,15 € y el de la línea 110,30 €.
   - **Cambio intencionado (D06):** el legacy muestra 110,31 € porque multiplica el precio sin redondear.
4. **Given** una línea ya añadida, **When** después cambia el precio del libro en el catálogo,
   **Then** la línea conserva el importe unitario del momento en que se añadió (RULE-020, conservada).
5. **Given** una cantidad vacía, no entera o fuera de los límites de FR-003, **When** se intenta
   añadir, **Then** se rechaza con un mensaje que dice qué corregir, y el carrito no cambia (RULE-009).
6. **Given** el visitante pulsa «Añadir» dos veces seguidas muy rápido sin tener carrito, **When** se
   procesan las dos peticiones, **Then** sigue teniendo un único carrito (RULE-019).
   - **Cambio intencionado:** el legacy podía crear dos carritos.

---

### User Story 2 - Cambiar cantidades y quitar artículos (Priority: P2)

En «Mi carrito», el visitante ajusta la cantidad de una línea con «+» y «−» o escribiéndola, y quita
las líneas que no quiere. Importes y total se recalculan en cada cambio.

**Why this priority**: sin esta historia el visitante solo puede acumular líneas. Es la segunda parte
del alcance de 003 y la que corrige más defectos del legacy (RULE-021).

**Independent Test**: con una línea del libro 1 en cantidad 3, pulsar «+» y comprobar cantidad 4 y
106,68 €; pulsar «−» dos veces y comprobar cantidad 2 y 53,34 €.

**Acceptance Scenarios**:

1. **Given** una línea con cantidad 3, **When** se pulsa «+», **Then** pasa a 4 y el importe de la
   línea y el total se recalculan (RULE-021, conservada).
2. **Given** una línea con cantidad 4, **When** se pulsa «−», **Then** pasa a 3 (RULE-021).
3. **Given** una línea con cantidad 1, **When** se pulsa «−», **Then** la línea se quita del carrito
   (RULE-021, conservada).
4. **Given** una línea con cantidad 5 guardada y otra pestaña que todavía muestra 2, **When** se pulsa
   «+» en esa pestaña, **Then** la cantidad pasa a 6, no a 3. Cuenta la cantidad guardada, y la
   pestaña muestra el valor actualizado (RULE-021).
   - **Cambio intencionado:** en el legacy, «+» parte de la cantidad mostrada.
5. **Given** una línea con cantidad 2, **When** el visitante escribe 5 y confirma, **Then** la cantidad
   pasa a 5.
   - **Cambio intencionado:** el legacy solo tiene «+» y «−».
6. **Given** una línea cualquiera, **When** el visitante la quita, **Then** desaparece del carrito y el
   total se recalcula.
   - **Cambio intencionado:** en el legacy solo se puede quitar bajando la cantidad a 0 con «−».
7. **Given** una línea con cantidad 99, el máximo de FR-003, **When** se pulsa «+» o se escribe 100,
   **Then** se rechaza con un mensaje y la cantidad no cambia.

---

### User Story 3 - Saber si hay algo en el carrito y verlo vacío (Priority: P3)

Desde cualquier página de la tienda, el visitante ve el enlace «Mi carrito» en cuanto tiene alguna
línea. Si vacía el carrito, ve que está vacío y que el total es 0,00 €.

**Why this priority**: mejora la navegación, pero las historias 1 y 2 ya son útiles sin ella.

**Independent Test**: con el carrito vacío no aparece «Mi carrito»; tras añadir un libro, sí; tras
quitarlo, deja de aparecer y la página del carrito dice que está vacío, con total 0,00 €.

**Acceptance Scenarios**:

1. **Given** un visitante sin carrito o con el carrito sin líneas, **When** abre cualquier página,
   **Then** no ve el enlace «Mi carrito» (RULE-029, conservada).
2. **Given** un carrito con el libro 1 × 2 y el libro 2 × 1, **When** abre cualquier página, **Then**
   ve «Mi carrito» con el número 3, la suma de las cantidades (RULE-029).
3. **Given** un carrito al que se le quita la última línea, **When** se muestra, **Then** dice que el
   carrito está vacío y el total es 0,00 € (RULE-005).
   - **Cambio intencionado:** en el legacy el total sale vacío.

---

### Edge Cases

- **El mismo libro dos veces:** con el libro 1 en cantidad 2, añadirlo con cantidad 3 deja una sola
  línea en cantidad 5 a 26,67 €. Con 98 en la línea, añadir 2 se rechaza (FR-005).
- **Libro inexistente:** añadir un libro que no existe se rechaza, y no se crea carrito ni línea.
- **Línea ajena:** cambiar o quitar una línea que no es del carrito del visitante (otra sesión, una
  línea ya borrada) se rechaza sin revelar si existe, y no cambia nada (RULE-022).
- **Línea ya quitada:** si otra pestaña ya la quitó, «+», «−» o quitarla de nuevo responden que ya no
  está en el carrito y muestran el carrito actual.
- **Libro sin descuento:** se vende a su precio de lista (RULE-001); la línea usa ese importe.
- **Libro de precio 0:** la línea y el total pueden valer 0,00 €; no es un error.
- **Muchos artículos:** el total no tiene límite propio, pero sí lo tienen el número de líneas y la
  cantidad de cada una (FR-003 y FR-016).
- **Fallo del servicio:** si no se puede guardar un cambio, el visitante ve un mensaje con la opción de
  reintentar, y el carrito que se muestra es el último guardado, no uno supuesto.
- **Sin sesión:** el visitante sin cuenta puede usar el carrito (FR-013).

## Requirements *(mandatory)*

### Functional Requirements

**Añadir (US1)**

- **FR-001**: Cualquier visitante DEBE poder añadir un libro del catálogo a su carrito desde la ficha
  del libro, con un campo de cantidad que empieza en 1. El libro lo identifica la tienda, no un precio
  que envíe el navegador (RULE-009, RULE-020).
  - Tras añadir, el visitante sigue en la ficha y ve una confirmación con la cantidad añadida y un
    enlace a «Mi carrito». La confirmación se anuncia a los lectores de pantalla.
  - **Cambio intencionado:** en el legacy la cantidad se escribe en una página aparte, sin valor por
    defecto, y después se vuelve a la ficha.
- **FR-002**: El carrito DEBE crearse al añadir el primer libro, y cada visitante DEBE tener uno
  solo, aunque lleguen dos altas a la vez (RULE-019).
  - **Cambio intencionado:** corrige el defecto de la tarjeta (doble clic, dos carritos).
- **FR-003**: La cantidad de una línea DEBE ser un número entero entre 1 y 99. Cualquier otro valor
  se rechaza con un mensaje y no cambia el carrito (RULE-009).
  - **Cambio intencionado:** el legacy acepta 0 y negativos (comprobado: −3 crea una línea de
    −35,06 € y el total sale negativo).
- **FR-004**: Al añadir un libro, la línea DEBE guardar como importe unitario el precio de venta de
  ese momento, calculado con RULE-001 y redondeado a céntimos como fija D06. Ese importe no cambia
  aunque después cambie el precio del libro (RULE-020, conservada).
  - La línea guarda también el título y la miniatura para mostrarlos.
- **FR-005**: Si el libro ya está en el carrito, añadirlo de nuevo DEBE sumar la cantidad a su línea,
  que conserva su importe unitario y su posición. Si la suma pasa de 99, se rechaza con un mensaje y la
  línea no cambia (RULE-020).
  - Cada libro aparece como mucho en una línea.
  - **Cambio intencionado:** el legacy crea siempre otra línea con el precio del momento (comprobado:
    añadir otra vez el libro 1 crea una tercera línea).

**Importes (US1, US2)**

- **FR-006**: El importe de una línea DEBE ser su cantidad por su importe unitario, en euros con dos
  decimales exactos (RULE-004).
  - **Cambio intencionado (D06):** el legacy multiplica en coma flotante un precio sin redondear y
    redondea solo al mostrar.
- **FR-007**: El total DEBE ser la suma de los importes de las líneas, sin gastos de envío,
  impuestos ni descuentos de carrito (RULE-005).
  - El total mostrado DEBE coincidir siempre con la suma de los importes de línea mostrados.
    **Cambio intencionado:** en el legacy dos líneas de 63,08 € suman 126,15 €.
  - Un carrito sin líneas DEBE valer 0,00 €. **Cambio intencionado:** en el legacy el total sale
    vacío.
- **FR-008**: Todos los importes los DEBE calcular la tienda, nunca el navegador. Se muestran en euros
  con dos decimales (RULE-026, D06).
- **FR-009**: Las líneas DEBEN mostrarse en el orden en que se añadieron (RULE-031 para el carrito,
  conservada). Cada línea muestra título, miniatura, importe unitario, cantidad e importe de línea, y
  enlaza a la ficha del libro.

**Cambiar y quitar (US2)**

- **FR-010**: «+» DEBE sumar 1 a la cantidad guardada de la línea y «−» restarle 1. Si la cantidad
  llega a 0, la línea se quita (RULE-021).
  - **Cambio intencionado:** se parte de la cantidad guardada, no de la mostrada.
  - «+» no puede pasar del máximo de FR-003.
- **FR-011**: El visitante DEBE poder escribir directamente la cantidad de una línea, con los límites
  de FR-003 (sin RULE propia: amplía RULE-021 y aplica RULE-009).
  - **Cambio intencionado:** el legacy solo ofrece «+» y «−».
- **FR-012**: El visitante DEBE poder quitar una línea con una sola acción (sin RULE propia: amplía
  RULE-021, que solo quita la línea al llegar a 0).
  - **Cambio intencionado:** en el legacy solo se quita bajando la cantidad a 0.
  - Quitar la última línea deja el carrito vacío; no da error.

**Pertenencia y seguridad**

- **FR-013**: El carrito DEBE pertenecer al visitante que lo creó en ese navegador (RULE-022). Nadie
  más puede verlo ni modificarlo.
  - Usarlo no requiere cuenta (RULE-010). **Cambio intencionado:** en el legacy el botón «Buy» solo se
    ve con sesión iniciada, aunque el servidor no lo comprueba. El alcance acordado de 004 incluye el
    carrito de visitante (`docs/agrupamiento.md`).
  - La tienda DEBE guardar el carrito y sus líneas, de modo que un reinicio del servicio no lo pierda.
    Mientras el visitante siga en la misma sesión del navegador, recupera su carrito tal como estaba.
    **Cambio intencionado:** en el legacy el carrito vive en memoria y se pierde al reiniciar
    (RULE-022).
  - Que el carrito sobreviva al cierre del navegador (identificador de visitante duradero), su
    caducidad y la combinación al iniciar sesión los decide 004 (P03). 003 no fija una caducidad
    propia.
- **FR-014**: Toda operación que modifica el carrito DEBE aceptarse solo si viene de la propia tienda,
  con protección frente a peticiones de otros sitios (D08). Una petición sin esa protección se
  rechaza y no cambia nada.
- **FR-015**: Cuando una operación se rechaza (cantidad no válida, libro inexistente, línea ajena o ya
  quitada), el visitante DEBE ver un mensaje que diga qué ha pasado, sin detalles internos, y el
  carrito no cambia (sin RULE: comportamiento nuevo; errores según D08).
- **FR-016**: Un carrito DEBE admitir como máximo 50 líneas, es decir, 50 libros distintos. Añadir un
  libro nuevo a un carrito con 50 se rechaza con un mensaje. Añadir más cantidad de un libro que ya
  está sigue el límite de FR-003 (sin RULE: límite nuevo decidido en *Clarifications*).
  - **Cambio intencionado:** el legacy no tiene límite.

**Navegación y accesibilidad (US3)**

- **FR-017**: El enlace «Mi carrito» DEBE mostrarse en las páginas de la tienda solo cuando el carrito
  tiene al menos una línea (RULE-029, conservada), junto con el número de unidades, que es la suma de
  las cantidades.
  - **Cambio intencionado:** el legacy muestra solo el enlace, sin número.
- **FR-018**: Todas las acciones del carrito DEBEN poder hacerse con el teclado. Los cambios de
  importe y total se anuncian a los lectores de pantalla, y la página se usa sin desplazamiento
  horizontal a 375, 768 y 1280 px (sin RULE: lo exige la constitución VI).

### Key Entities *(include if feature involves data)*

- **Carrito**: pertenece a un visitante (FR-013). Lo usa también 004.
  - Atributos: fecha de creación y sus líneas.
  - Valor derivado: el total (FR-007).
- **Línea del carrito**: un libro del catálogo con su cantidad (1..99). Hay como mucho una línea
  por libro.
  - Guarda el importe unitario congelado (FR-004) y el título y la miniatura del momento.
  - Valor derivado: el importe de la línea (FR-006).
  - Su posición sigue el orden de alta (FR-009).
- **Libro** (de 001/002, solo lectura): aporta el precio de venta en el momento de añadir.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: Los importes de los escenarios de la US1 coinciden al céntimo: 53,34 €, 116,42 €,
  55,15 € y 110,30 €.
  - En 100 carritos de prueba con libros y cantidades al azar, el total mostrado es siempre la suma
    exacta de los importes de línea mostrados.
- **SC-002**: Un visitante añade un libro desde la ficha y ve su carrito actualizado en menos de 1
  segundo; cambiar una cantidad o quitar una línea también tarda menos de 1 segundo.
- **SC-003**: Ninguna cantidad fuera de los límites de FR-003 llega a guardarse: 0, −3, vacío, «abc»,
  «1.5» y 100 se rechazan todos.
- **SC-004**: Un carrito con líneas se recupera intacto tras reiniciar el servicio, en la misma
  sesión del navegador. Ningún visitante puede ver ni cambiar el carrito de otro: probado con dos
  visitantes a la vez sobre todas las operaciones.
- **SC-005**: Cada regla P0 de 003 (RULE-004, 005, 009, 010, 019, 020, 021, 022 y 026) figura en
  `docs/trazabilidad.md` con su estado y una prueba automática que la nombra.
- **SC-006**: El recorrido completo (añadir dos libros, «+», «−», escribir una cantidad, quitar una
  línea, vaciar el carrito) se completa solo con el teclado, sin infracciones graves de accesibilidad,
  en los tres anchos.

## Assumptions

- **Precio:** el precio de venta lo calcula la pieza común del catálogo (RULE-001, D06), ya
  implementada en 001. 003 no repite el cálculo.
- **Botón de añadir:** el botón está en la ficha del libro, que hace 002 (FR-011 de 002 le reserva el
  sitio). 003 define qué hace. Si la ficha no estuviera lista, la US1 se prueba desde la página del
  carrito o directamente contra el servicio.
- **Visitante:** en 003 es quien usa la tienda desde un navegador, tenga o no cuenta. Hasta 004, el
  carrito dura lo que dura la sesión de ese navegador, aunque se reinicie el servicio (FR-013).
- **Formato:** importes en euros con formato español (coma decimal, «€» detrás), como en 001 y 002.
  El legacy usa «€ 1,234.50»; es un cambio de presentación, no de valor.
- **Pedidos:** confirmar el pedido no existe en el sistema nuevo, así que el carrito no se vacía por
  ese motivo (P02).
- **Reparto:** responsable `aggg15`, revisa `abcb5-ua` (`docs/agrupamiento.md`).
