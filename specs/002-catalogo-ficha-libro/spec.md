# Especificación: Catálogo · Ficha de libro

**Rama**: `002-catalogo-ficha-libro`

**Creada**: 2026-12-10

**Estado**: Borrador

**Issue**: #3 · **Responsable**: `abcb5-ua` · **Revisor**: `aggg15`

**Entrada**: «Ficha de libro del catálogo público: datos del libro, autores, precio de lista, descuento,
precio de venta y ahorro, valoración, reseñas editoriales y comentarios, a partir de las reglas
extraídas del legacy (`analysis/BookStore/BUSINESS_RULES.md`) y de la revisión de las P0
(`docs/memoria.md` §2.3)».

**Fuentes**: `analysis/BookStore/BUSINESS_RULES.md` (RULE-001, 002, 003, 006, 008, 010, 011, 012, 013,
014, 018, 023, 026, 030, 031), `analysis/BookStore/DATA_OBJECTS.md`, `docs/decisiones.md` (O01, O02,
O03, O06; P04), `docs/memoria.md` §2.3 y la ficha del legacy (`page21`: unidades `dau3`, `pwu5`,
`pwu6`, `enu12`; reseñas en `page69`/`pwu16`).

## Escenarios de usuario y pruebas *(obligatorio)*

### Historia 1 · Consultar la ficha de un libro (Prioridad: P1)

Un visitante, con o sin sesión, abre la ficha de un libro desde un listado del catálogo y ve sus
datos: título, portada, descripción, categoría, autores, ISBN, idioma, páginas y año de publicación,
y los importes (precio de lista, descuento, precio de venta y ahorro).

**Por qué esta prioridad**: es el núcleo de la ficha y lo único que necesitan 001 (enlazar a la
ficha) y 003 (añadir al carrito desde ella). Sin esta historia no hay nada que mostrar.

**Prueba independiente**: con el catálogo migrado, abrir la ficha del libro 1 y del libro 2 y
comparar cada dato con el legacy.

**Escenarios de aceptación**:

1. **Dado** el libro 1 (precio de lista 30, descuento 11.1), **cuando** un visitante abre su ficha,
   **entonces** ve el precio de lista 30,00 €, el descuento 11,1 % y el precio de venta 26,67 €
   (RULE-001).
2. **Dado** el libro 2 (precio de lista 145, descuento 56.5), **cuando** se abre su ficha,
   **entonces** el precio de venta es 63,08 € (RULE-001, RULE-026).
3. **Dado** el libro 1, **cuando** se abre su ficha, **entonces** el ahorro mostrado es 3,33 €
   (RULE-002).
4. **Dado** un libro cuyo ISBN en los datos del legacy tiene un espacio final, **cuando** se abre su
   ficha, **entonces** el ISBN aparece con 10 caracteres, sin espacios (RULE-013).
5. **Dado** un libro con varios autores, **cuando** se abre su ficha, **entonces** aparecen todos sus
   autores ordenados por nombre.
6. **Dado** un identificador de libro que no existe, **cuando** se pide su ficha, **entonces** se
   muestra un aviso de «libro no encontrado» y no un error interno.

---

### Historia 2 · Leer comentarios y reseñas editoriales (Prioridad: P2)

Cualquier visitante ve en la ficha cuántos comentarios y reseñas editoriales tiene el libro y puede
leerlos: los comentarios por orden de alta y las reseñas de la más reciente a la más antigua.

**Por qué esta prioridad**: aporta la información de opinión que ya ofrece el legacy, pero solo es de
lectura y se apoya en la historia 1.

**Prueba independiente**: abrir la ficha de un libro con comentarios y reseñas de la semilla y
comprobar los recuentos y el orden.

**Escenarios de aceptación**:

1. **Dado** un libro con 3 comentarios y ninguna reseña, **cuando** se abre su ficha, **entonces**
   se indican 3 comentarios y 0 reseñas (RULE-008).
2. **Dado** un libro con más de 10 comentarios, **cuando** se abre su ficha, **entonces** se
   muestran 10 por página, del más antiguo al más reciente, y se puede pasar de página (RULE-030,
   RULE-031).
3. **Dado** un libro con reseñas editoriales, **cuando** se abren, **entonces** cada una muestra su
   texto, el revisor y la fecha, de la más reciente a la más antigua, 5 por página (RULE-023,
   RULE-030).
4. **Dado** cualquier usuario, incluido un administrador, **cuando** consulta las reseñas,
   **entonces** no se le ofrece editarlas ni borrarlas, y el sistema rechaza cualquier intento de
   hacerlo (RULE-018).

---

### Historia 3 · Comentar y valorar un libro (Prioridad: P3)

Un usuario con sesión iniciada escribe un comentario sobre un libro o le da una valoración de 1 a 5.
Un visitante sin sesión ve la valoración media, pero se le invita a iniciar sesión para comentar o
valorar.

**Por qué esta prioridad**: es la única parte de la ficha que escribe datos y depende de la pieza
mínima de identidad (004).

**Prueba independiente**: con un usuario de prueba, publicar un comentario y una valoración y
comprobar que suben el recuento y la media; repetir sin sesión y comprobar el rechazo.

**Escenarios de aceptación**:

1. **Dado** un usuario con sesión en la ficha del libro 4, **cuando** envía el comentario «Muy útil»,
   **entonces** el comentario aparece con la fecha del servidor y el recuento sube en 1 (RULE-012).
2. **Dado** un usuario con sesión, **cuando** envía un comentario vacío, **entonces** se rechaza con
   un mensaje junto al campo y no se guarda nada (RULE-012).
3. **Dado** un visitante sin sesión, **cuando** intenta comentar o valorar, incluso llamando
   directamente al servicio, **entonces** se rechaza y no se guarda nada (RULE-010).
4. **Dado** un usuario con sesión, **cuando** envía una valoración de 9 o de 0, **entonces** se
   rechaza (RULE-011).
5. **Dado** un libro sin valoraciones, **cuando** un usuario lo valora con 4, **entonces** la
   valoración del libro es 4 (RULE-006).
6. **Dado** un libro con valoración 4, **cuando** otro usuario lo valora con 1, **entonces** la
   valoración del libro es [NEEDS CLARIFICATION: ¿se conserva la semisuma del legacy (2,5) o se pasa a
   la media de todos los votos con un voto por usuario?] (RULE-006).

---

### Casos límite

- Libro sin descuento en los datos: se vende a su precio de lista (descuento 0 %), no queda sin
  precio como en el legacy (RULE-001, Cambio intencionado).
- Descuento fuera de 0–100: los datos no pueden contenerlo; el catálogo nunca muestra un precio de
  venta negativo ni mayor que el de lista (RULE-001, RULE-014).
- Libro sin categoría (posible en el legacy tras borrar una categoría sin destino, RULE-025): la
  ficha se muestra igual e indica «Sin categoría».
- Libro sin portada: se muestra un marcador accesible en su lugar.
- Libro sin comentarios o sin reseñas: se indica 0 y un estado vacío explícito, no un error.
- Comentario muy largo: se rechaza por encima de 10.000 caracteres (límite del legacy, RULE-012).
- Identificador de libro no numérico: se trata como «libro no encontrado».

## Requisitos *(obligatorio)*

### Requisitos funcionales

**Datos e importes (historia 1)**

- **FR-001**: La ficha DEBE mostrar del libro el título, la portada, la descripción, la categoría, la
  lista de autores, el ISBN, el idioma, el número de páginas y el año de publicación. *Cambio
  intencionado*: el legacy solo muestra título, portada, descripción, categoría, autores e importes
  (`dau3`); ISBN, idioma, páginas y año existen en los datos pero no se ven.
- **FR-002**: El precio de venta DEBE ser el precio de lista menos el descuento, que es un porcentaje:
  precio de lista − precio de lista × descuento / 100, calculado por el sistema y nunca enviado por
  el cliente (RULE-001).
- **FR-003**: Un libro sin descuento registrado DEBE tratarse como descuento 0 % y venderse a su
  precio de lista (RULE-001). *Cambio intencionado*: en el legacy se queda sin precio.
- **FR-004**: La ficha DEBE mostrar el ahorro, igual al precio de lista menos el precio de venta
  (RULE-002). *Cambio intencionado*: el legacy lo calcula pero no lo muestra al cliente.
- **FR-005**: Los importes DEBEN calcularse con [NEEDS CLARIFICATION: moneda, escala y modo de
  redondeo del precio de venta y del ahorro, P04, coordinado con 003] (RULE-001, RULE-026).
- **FR-006**: El descuento DEBE mostrarse como porcentaje (por ejemplo, «11,1 %») y los importes como
  moneda con dos decimales (RULE-026). *Cambio intencionado*: el legacy muestra el descuento como
  moneda («€ 11.10»).
- **FR-007**: El ISBN DEBE mostrarse sin espacios iniciales ni finales y con 10 caracteres para los
  60 libros migrados (RULE-013). La normalización la hace la migración del catálogo de 001; esta
  especificación la verifica en la ficha.
- **FR-008**: Los datos del libro que consume la ficha DEBEN cumplir en origen, no solo en un
  formulario: título e ISBN presentes, ISBN único, precio de lista ≥ 0 y descuento entre 0 y 100
  (RULE-013, RULE-014). *Cambio intencionado*: el esquema del legacy no exige nada de esto.
- **FR-009**: La ficha DEBE mostrar todos los autores del libro, ordenados por nombre (RULE-031).
  *Cambio intencionado*: el legacy los pagina de 3 en 3 (RULE-030, `pwu6`).
- **FR-010**: Pedir la ficha de un libro inexistente DEBE responder «libro no encontrado», sin
  detalles internos.
- **FR-011**: La ficha DEBE ofrecer la acción de añadir al carrito según lo que decidan 003 y 004;
  esta especificación solo reserva su sitio y no define su comportamiento (RULE-010).

**Comentarios y reseñas (historia 2)**

- **FR-012**: La ficha DEBE mostrar el número de comentarios y el número de reseñas editoriales del
  libro, 0 incluido (RULE-008).
- **FR-013**: Los comentarios DEBEN listarse del más antiguo al más reciente, 10 por página, con su
  texto y su fecha (RULE-030, RULE-031).
- **FR-014**: Las reseñas editoriales DEBEN listarse de la más reciente a la más antigua, 5 por
  página, con su texto, el revisor y la fecha (RULE-023, RULE-030).
- **FR-015**: Nadie PUEDE crear, editar ni borrar reseñas editoriales desde el catálogo público; el
  sistema DEBE rechazar esos intentos sin depender de la interfaz (RULE-018). La gestión de reseñas es
  de Administración, fuera de alcance. *Cambio intencionado*: el legacy ofrece editar y borrar al
  usuario con OID 2, y solo lo comprueba en la interfaz.

**Comentar y valorar (historia 3)**

- **FR-016**: Solo un usuario con sesión iniciada PUEDE comentar o valorar, y el sistema DEBE
  comprobarlo en cada petición (RULE-010). *Cambio intencionado*: el legacy solo oculta los botones y
  acepta las peticiones directas de un visitante.
- **FR-017**: Un comentario DEBE tener texto no vacío de hasta 10.000 caracteres; el sistema le pone
  la fecha y hora del servidor y lo asocia al libro desde el que se envía (RULE-012).
- **FR-018**: El comentario DEBE guardar quién lo escribió, aunque la ficha no lo muestre (RULE-012).
  *Cambio intencionado*: el legacy no registra el autor.
- **FR-019**: Una valoración DEBE ser un entero entre 1 y 5, y el sistema DEBE rechazar cualquier otro
  valor (RULE-011). *Cambio intencionado*: el legacy solo lo limita en el desplegable.
- **FR-020**: La valoración del libro DEBE calcularse como [NEEDS CLARIFICATION: semisuma del legacy o
  media de todos los votos con un voto por usuario] (RULE-006).
- **FR-021**: Los comentarios no se PUEDEN editar ni borrar desde el catálogo, como en el legacy
  (RULE-012).

**Reglas que no se implementan**

- **FR-022**: «Compute Saving» de la ficha de administración no se reproduce: el ahorro lo calcula
  siempre el sistema (FR-004). Estado de RULE-003 y O02: *Descartada* (Administración fuera de
  alcance).

**Calidad**

- **FR-023**: La ficha DEBE cumplir WCAG 2.2 AA (navegable con teclado, foco visible, texto
  alternativo en la portada, etiquetas en los formularios) y adaptarse a 375, 768 y 1280 píxeles sin
  desplazamiento horizontal, con estados explícitos de carga, error y vacío.

### Entidades clave

- **Libro**: título, ISBN, descripción, portada (y miniatura), idioma, páginas, año de publicación,
  precio de lista, descuento (%), destacado y valoración. Pertenece como mucho a una categoría.
  Precio de venta y ahorro son derivados.
- **Autor**: nombre. Un libro tiene uno o más autores; un autor puede tener varios libros.
- **Comentario**: texto, fecha de alta, libro y autor (usuario).
- **Reseña editorial**: texto, revisor y fecha; pertenece a un libro. Solo lectura en este alcance.
- **Valoración**: valor 1–5 que da un usuario a un libro.

## Criterios de éxito *(obligatorio)*

### Resultados medibles

- **SC-001**: Para los 60 libros migrados, el precio de lista, el descuento, el precio de venta y el
  ahorro de la ficha coinciden con el legacy redondeado a dos decimales (incluidos 26,67 € y 63,08 €).
- **SC-002**: Los 60 ISBN se muestran con 10 caracteres y ninguno tiene espacios (hoy 41 tienen 11).
- **SC-003**: Los recuentos de comentarios y reseñas de los 60 libros coinciden con la semilla del
  legacy (88 comentarios y 60 reseñas en total).
- **SC-004**: El 100 % de los intentos de comentar o valorar sin sesión, o de editar o borrar
  reseñas, se rechazan, incluidos los que no pasan por la interfaz.
- **SC-005**: Un visitante encuentra el precio de venta de un libro en su ficha sin desplazarse, en
  cualquiera de los tres anchos de pantalla.
- **SC-006**: El análisis automático de accesibilidad de la ficha no da infracciones graves ni
  críticas en ninguno de los tres anchos.
- **SC-007**: Cada regla P0 de esta especificación (RULE-001, 010, 013, 014, 018 y 026) tiene una
  prueba automática que la nombra y se ejecuta en CI.

## Supuestos

- 001 aporta el esqueleto común (backend, frontend, compose), la migración del catálogo (V1–V9) con
  libros, autores, categorías, comentarios y reseñas, y la normalización de los ISBN. Si 002 necesita
  más datos o restricciones, los añade en su rango V10–V19.
- La pieza mínima de identidad (inicio de sesión y usuario) llega con 004. Hasta entonces, la
  historia 3 no se puede completar; las historias 1 y 2 no dependen de ella.
- Los libros relacionados (`BOOK_RELATED_BOOK`) no aparecen en la ficha del legacy y quedan fuera de
  002.
- El enlace a «Mi carrito» (RULE-029) y el botón de añadir al carrito pertenecen a 003/004.
- La gestión de libros, reseñas y categorías (Administración) queda fuera de alcance: RULE-003,
  RULE-018 (edición) y RULE-023 (alta y edición) solo afectan aquí a la lectura.
- Los comentarios y reseñas existentes se migran tal cual; los comentarios del legacy no tienen
  autor.
