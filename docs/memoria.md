# Memoria · Práctica SDD Parte II · Modernización de BookStore

<!-- Estructura del apartado 8.3 del enunciado. Las notas en comentarios indican qué va en cada
     apartado; se borran al redactarlo. -->

## Portada

- Grupo: G27
- Integrantes: Antonio García Gómez · `aggg15` — Ana Bernabeu Castillo · `abcb5-ua`
- Módulos: Catálogo y Carrito
- Fecha: _pendiente_

## Repositorio

<https://github.com/aggg15/bookstore-modernizacion>. `main` solo acepta cambios por PR, con una
aprobación del otro integrante y las tres comprobaciones de la CI en verde, también para
administradores. Un push directo se rechaza (`docs/evidencias/f0-comprobaciones.txt`).

| Etiqueta | Commit | Fecha | Qué marca |
|---|---|---|---|
| `v0-analisis` | `5339fea` | 2026-12-09 | Fase 1 revisada: assess, map y extract-rules (#7) |
| `001-clarify` | `c7ff9f0` | 2026-12-10 | Especificación 001 aclarada |
| `001-implementada` | `c3f8fa3` | 2026-12-10 | 001 integrada en `main` (#20) |
| `002-clarify` | `5442849` | 2026-12-10 | Especificación 002 aclarada |
| `002-implementada` | `914356b` | 2026-12-10 | 002 integrada en `main` (#18) |
| `003-clarify` | `fb1df00` | 2026-12-10 | Especificación 003 aclarada |
| `003-implementada` | `9d78ac5` | 2026-12-10 | 003 integrada en `main` (#24) |
| `004-clarify` | `8ab6924` | 2026-12-10 | Especificación 004 aclarada |

Falta `004-implementada`.

## 1. Introducción

**Objetivo.** Modernizar BookStore, una tienda de libros generada con WebRatio. El legacy está hecho
con:
- Struts 1 y JSP;
- lógica declarativa en descriptores;
- Hibernate sobre Derby para los datos y H2 en memoria para el carrito.

La arquitectura destino es:
- Java 25 y Spring Boot 4, en un monolito modular;
- Next.js con TypeScript y Tailwind;
- PostgreSQL 18 con Flyway;
- una API REST con OpenAPI.

**Método:**
1. Ingeniería inversa con el plugin `code-modernization`. Sus reglas se tratan como hipótesis y se
   comprueban contra el código y la aplicación en ejecución.
2. Reconstrucción guiada por especificaciones con Spec Kit, conservando el comportamiento comprobado y
   marcando como «Cambio intencionado» cada diferencia deliberada.

**Alcance:**
- **Análisis:** se analiza todo el sistema (assess, map y extract-rules), con sus seis módulos:
  Catálogo, Carrito, Pedidos, Identidad, Administración e Informes.
- **Modernización:** solo Catálogo y Carrito, en cuatro especificaciones de dos responsables:

| Especificación | Responsable | Revisa |
|---|---|---|
| 001 · Catálogo: navegación, categorías y búsqueda | `aggg15` | `abcb5-ua` |
| 002 · Catálogo: ficha de libro | `abcb5-ua` | `aggg15` |
| 003 · Carrito: artículos e importes | `aggg15` | `abcb5-ua` |
| 004 · Carrito persistente | `abcb5-ua` | `aggg15` |

Pedidos, Identidad, Administración e Informes no se implementan. La excepción es la identidad mínima
que necesita 004.

**Segundo módulo: Carrito** ([D02](decisiones.md#d02)):
- Es el que recomienda el enunciado.
- Solo depende de Catálogo, que le da el precio de venta.
- Sus reglas son cálculos verificables: precio unitario, cantidades y totales.
- Su cambio intencionado principal está bien delimitado: el carrito se guarda en PostgreSQL, en vez de
  en la H2 de la sesión.

## 2. Análisis del legacy

### 2.1. Síntesis crítica del assessment
<!-- ASSESSMENT.md: inventario, deuda, seguridad. Contrastar sus dominios con los seis módulos de la
     arquitectura destino y comentar si el patrón recomendado coincide con la reconstrucción decidida. -->

### 2.2. Mapa del sistema y piezas de cada módulo
<!-- A partir de topology.json / TOPOLOGY.html: JSP, descriptores, entidades y tablas de Catálogo y de
     Carrito. Patrón usado para extract-rules. -->

### 2.3. Revisión de las reglas extraídas
<!-- Para cada regla P0 de los módulos: comprobada en el código (fichero:línea) y, si es posible, en la
     aplicación en ejecución. Tablas de confirmadas, corregidas y descartadas, con ejemplos y citas.
     Contrastar también las observaciones previas O01–O11 de docs/decisiones.md.
     Mencionar cualquier texto con forma de instrucción encontrado en el legacy (no se sigue). -->

#### Reglas P0 de 002 (ficha de libro) y 004 (carrito persistente) · revisa `abcb5-ua`

Revisión del 2026-12-08:

- **Código:** `legacy/BookStore`, verificado con el manifiesto del grupo (1536 ficheros idénticos).
- **Aplicación:** el legacy en ejecución (`http://localhost:8088`), arrancado desde una copia aparte del
  zip de Moodle. Se probó con tres perfiles (visitante, usuario cliente y administrador de los datos de
  demostración) y con peticiones HTTP reproducibles.
- **Sin pruebas destructivas:** no se probó nada que borre o modifique datos de referencia (guardar
  libros, borrar reseñas).

| Regla | Veredicto | Código | Aplicación en ejecución |
|---|---|---|---|
| RULE-001 | **Confirmada** | `structure.sql:217-219` (`BOOK_PRICE_VIEW`); la misma fórmula en `mathu2.descr:4` | Libro 1: lista € 30.00, descuento 11.1, precio € 26.67. Libro 2: lista € 145.00, descuento 56.5, precio € 63.08 (valor exacto 63,075). |
| RULE-010 | **Confirmada** (también el defecto) | `page21.descr:167` (`cexpr17`), aplicada con `not(...)` en `page21.jsp:523-530` | El visitante no ve «Buy» ni «Comment»; el usuario con sesión ve los dos. **Defecto comprobado:** un visitante que llama directamente a `page4.do` añade al carrito sin sesión, así que la restricción solo está en la interfaz. |
| RULE-013 | **Confirmada en el código** | `enu3.descr:66-123`: `vl2` exige longitud `eq 10` (`:72-75`) y hay 9 `MandatoryValidationRule` | No se probó guardando (modificaría el catálogo de referencia). Comprobado en `data.sql`: **41 de los 60 ISBN tienen 11 caracteres** (espacio final). La migración Flyway debe aplicarles `trim`. |
| RULE-014 | **Confirmada** | `structure.sql:34-50`: solo `OID not null` y la PK; `LIST_PRICE` y `DISCOUNT` son `double` | — (solo esquema) |
| RULE-018 | **Confirmada**, con una precisión | `page69.descr:73` (`cexpr21` `UserCtxParam == '2'`); se muestra en `page69_miu15.jsp`, al que se llega con «Reviews» (`ln12` → `miu15`) | Visitante y usuario cliente: sin «Edit» ni «Delete». Administrador: ve `ln260` «Edit» y `ln261` «Delete». **Precisión:** el OID 2 es la cuenta de administrador de `data.sql`, así que en la práctica equivale a «solo el administrador», pero está fijado por OID, no por rol. |
| RULE-026 | **Confirmada** (también el defecto) | `_i18n.descr:5,15` (`sbt1` = «€ #,##0.00», locale `en_US`) | Los importes se ven con dos decimales (63,075 → «€ 63.08»). **Defecto comprobado:** el descuento sale como moneda («€ 11.10», «€ 56.50»). |
| RULE-019 | **Corregida** (mecanismo) | `inn11.descr:16-23` (IsNotNull sobre `seu19`); `cru6.descr` crea el carrito con la fecha | Comportamiento confirmado: sin carrito no aparece «My Cart»; al añadir se crea un carrito con fecha y las altas siguientes reutilizan el mismo (un carrito y varias líneas). **Corrección:** la tarjeta dice que `seu19` lee los carritos «sin filtro porque la base es privada de la sesión». En realidad, `jdbc:h2:mem:session_vdb` (`session_vdb.hibernate.cfg.xml:11`) es **una sola base para toda la JVM**, y el aislamiento lo da el filtro Hibernate `ownerFilter` (`WROWNERID = :ownerId`, `Cart.hbm.xml:5-7,23`), que se aplica de forma implícita a la HQL de `seu19`. El OID sale de un `IncrementGenerator` global (`Cart.hbm.xml:10`): en la prueba, sesiones distintas recibieron los carritos 5, 7 y 8. |
| RULE-022 | **Corregida** (mecanismo; el comportamiento se confirma) | `datamodel.xml:82` (`volatileSession`, `session_vdb`); `lou2.descr:5` y `lou4.descr:5` (`InvalidateSession=false`) | Tras el Logout, el carrito y «My Cart» siguen visibles en ese navegador (defecto confirmado). El carrito de un visitante se conserva al iniciar sesión en la misma sesión HTTP. Una sesión nueva no ve los carritos de otras. **Corrección:** la frase «ningún selector filtra por `WROWNERID`» es falsa: filtra el `ownerFilter` de Hibernate (ver RULE-019). El propietario es la sesión, no el usuario, lo que coincide con O09 de [decisiones](decisiones.md). |

Otras comprobaciones:

- **Reglas del carrito (de 003, solo observadas):** añadir dos veces el libro 1 creó dos líneas
  (RULE-020, O07). El total, € 92.77, coincide con la suma de los importes parciales (€ 53.34 + € 12.76 + € 26.67).
- **Contraste con O01–O11** (las que afectan a 002 y 004):
  - Coinciden con lo observado: O01, O03, O06 (y su elusión directa por `page4.do`, que O06 no menciona),
    O07 y O09.
  - O09 es más precisa que la tarjeta RULE-022.
- **Tarjetas corregidas:** RULE-019 y RULE-022 se han corregido en `analysis/BookStore/BUSINESS_RULES.md`
  (y `WROWNERID` en `DATA_OBJECTS.md`), con una nota «Revisión humana» que deja constancia del texto original.
  - No se ha encontrado texto con forma de instrucción en los ficheros leídos para esta revisión.
- **Consecuencias para las especificaciones:**
  - 004 debe marcar como «Cambio intencionado» que el carrito se asocie al usuario y sobreviva a la
    sesión, y también la compra como visitante (RULE-010, RULE-022).
  - 002 debe decidir con `/speckit-clarify` cómo se muestra el descuento (porcentaje) y el redondeo
    (RULE-026).
  - La migración debe normalizar los ISBN (RULE-013).

#### Reglas P0 de 001 y 003 · revisa `aggg15`

> Las comprobaciones de este apartado las hizo Claude Code el 2026-12-09 a petición de `aggg15`, que
> revisó y confirmó los veredictos ese mismo día.

Revisión del 2026-12-09:

- **Código:** `legacy/BookStore`, verificado con el manifiesto del grupo (1536 ficheros idénticos).
- **Aplicación:** una instancia del legacy **desechable**, levantada desde una copia aparte en
  `http://localhost:8089` con su propio volumen. Se usó para poder probar lo que modifica datos (borrar
  categorías, cambiar el descuento de un libro), y se eliminó al terminar. La instancia habitual de
  `http://localhost:8088` no se tocó.
- **Perfiles:** visitante, usuario cliente (OID 1) y administrador (OID 2) de los datos de
  demostración. Las credenciales se leen de `data.sql` al ejecutar y no se copian en ningún sitio.
- **Reproducible:** los scripts y la salida completa de una ejecución sobre una base recién creada están
  en [`docs/evidencias/revision-p0-001-003/`](evidencias/revision-p0-001-003/README.md).

| Regla | Veredicto | Código | Aplicación en ejecución |
|---|---|---|---|
| RULE-004 | **Confirmada** | `session_vdb.prepare.sql:29-31` (`CART_ITEM_PARTIAL_AMOUNT_VIEW` = `QUANTITY * UNITARY_AMOUNT`) | Libro 1 × 2: importe unitario € 26.67, importe de la línea € 53.34. |
| RULE-005 | **Confirmada** (también los defectos) | `session_vdb.prepare.sql:35-40` (`sum` con `left outer join`, sin redondeo) | 26.67 × 2 + 63.075 → «€ 116.42». **Descuadre comprobado:** dos líneas del libro 2 se muestran como «€ 63.08» cada una, pero el total es «€ 126.15» (no 126.16). **Carrito vacío:** al quitar la última línea, el carrito sigue existiendo y «total amount» sale vacío, no «€ 0.00». |
| RULE-009 | **Confirmada** (también el defecto) | `enu2.descr:12-24`: `fld2` entero con una única `MandatoryValidationRule` (`mnd12`) | Vacía: «mandatory field» y no se crea nada. **0 y −3 se aceptan:** crean líneas de importe € 0.00 y −€ 35.06, y el total sale negativo. «abc» y «1.5» los rechaza la conversión a entero («the entered value must be an integer»), no una regla. |
| RULE-020 | **Confirmada** | `oln103.descr:17` (`seu20.att26` = `price` → `cru7.att32` = `unitaryAmount`); `cru7.descr:8-17` | Añadir otra vez el libro 1 crea una tercera línea en lugar de sumar. **Precio congelado:** con una línea del libro 6 a € 24.35, el administrador cambia el descuento de 2.6 a 50 (la ficha pasa a € 12.50); la línea existente conserva € 24.35 y la nueva entra a € 12.50. |
| RULE-021 | **Confirmada** (también los defectos) | `addORremovefromcart.groovy:9-22`; los botones envían la cantidad mostrada (`miu12.icp188`) | «+» sobre 3 → 4; «−» sobre 4 → 3; «−» sobre 1 borra la línea; al vaciar el carrito desaparece «My Cart». **Defecto comprobado:** con la línea en 5, un «+» que envía 2 como cantidad mostrada (otra pestaña) la deja en 3. **Con −3** (RULE-009), «+» borra la línea. |
| RULE-016 | **Confirmada** (también el defecto) | `hinu2.descr:11-15` (`oid not in (?)`, `order by category`) | «Edit Parent» de 9 «Art» ofrece las otras 13 categorías ordenadas por nombre, sin la 9. **Ciclo comprobado:** poner la 9 como padre de la 1 (que es su padre) se guarda sin error, y queda 1 → 9 → 1. La portada sigue cargando porque lista las categorías en plano (O04). |
| RULE-017 | **Confirmada** | `_model.descr:12-17` (`sv3` «Administration», `protected="true"`) | `page5`, `page1`, `page43` y `page42`: el visitante y el cliente reciben «Login Required»; el administrador entra en las cuatro. |
| RULE-025 | **Corregida** | `switch6.descr:4-23`; destino `sfld12` en `enu17.descr:12-19`, con la validación declarada pero sin reglas | Borrar 10 «Graphic Design» con destino 8: sus 6 libros pasan a la 8 (12 en total); el desplegable no ofrece la propia 10. **Corrección 1:** el destino no es obligatorio. Con «No selection», la 9 «Art» se borra sin aviso y sus 6 libros (OID 3, 4, 22, 23, 24 y 25) quedan sin categoría en la ficha pública. **Corrección 2:** la tarjeta suponía que borrar una raíz sin libros fallaría por la clave foránea; borrar la raíz 7 funciona y deja sus hijas 23 y 24 como raíces. Las subcategorías pasan a raíz por el propio borrado, en los dos casos: `dcnu1` («Delete Subcategories») solo separa la categoría borrada de su padre (rol `rel10`, `dcnu1.descr:4,11` y `Category.hbm.xml:64-66`), y la raíz 7 se borra por `oln205` → `dlu14`, sin pasar por él. |

Otras comprobaciones:

- **Comprobación cruzada de reglas de 002 y 004** (al menos tres, según la issue #1): coinciden con la
  revisión de `abcb5-ua`.
  - RULE-001 y RULE-026: libro 1 «€ 30.00 / € 11.10 / € 26.67»; libro 2 «€ 145.00 / € 56.50 / € 63.08»
    (lista / descuento mostrado como moneda / precio).
  - RULE-010: el visitante no ve «Buy», pero una petición directa a `page4.do` le crea un carrito.
  - RULE-022: tras el Logout, el carrito y «My Cart» siguen en esa sesión.
- **Revisión del commit f266f04** (RULE-019 y RULE-022): las citas son correctas.
  - `session_vdb.hibernate.cfg.xml:11` es `jdbc:h2:mem:session_vdb`.
  - El `ownerFilter` está en `Cart.hbm.xml:5-7,23` y `CartItem.hbm.xml:5-7,24`, y el `IncrementGenerator`
    en `Cart.hbm.xml:10`.
  - En las pruebas, cada sesión tuvo su propio carrito.
- **Para 002 (RULE-013):** el formulario de edición de libros no precarga «authors list», que es obligatorio.
  Para guardar cualquier cambio, el administrador tiene que volver a escribir los autores.
- **Contraste con O01–O11** (las que afectan a 001 y 003):
  - Coinciden: O03 (importes en `double`: el total 116.415 sale «€ 116.42» y −3 × 11.6865 sale «−€ 35.06»), O04 (portada en plano), O07 y O08.
  - O08 se queda corta: no menciona que se aceptan 0 y negativos, ni que «+» parte de la cantidad
    mostrada.
  - O05 (búsqueda solo en administración) no es P0 y no se ha comprobado aquí.
- **Tarjetas corregidas:** RULE-025 en `analysis/BookStore/BUSINESS_RULES.md`, con una nota «Revisión humana»
  que deja constancia del texto original. RULE-009 y RULE-016 pasan a confianza High, con lo comprobado.
- **Texto con forma de instrucción:** no se ha encontrado en los ficheros leídos para esta revisión.
- **Consecuencias para las especificaciones:**
  - 003 debe:
    - fijar la cantidad mínima (RULE-009);
    - decidir si añadir el mismo libro suma a la línea existente (RULE-020);
    - calcular el total a partir de importes ya redondeados, o redondear solo el total (RULE-005 y
      RULE-026; se decide con `/speckit-clarify`);
    - mostrar «€ 0.00» con el carrito vacío;
    - hacer que «+» y «−» partan de la cantidad guardada.

    Lo que cambie respecto al legacy va como «Cambio intencionado».
  - 001 debe impedir ciclos (RULE-016). Si incluye la baja de categorías, que es de la administración,
    debe exigir el destino y decidir qué pasa con las subcategorías (RULE-025).
  - En 001, RULE-025 queda **Descartada (fuera de alcance: Administración)** (FR-016,
    `docs/trazabilidad.md`). Los defectos comprobados arriba (destino opcional, libros sin categoría,
    subcategorías que pasan a raíz) son la entrada de una futura especificación de Administración.

## 3. Diseño

<!-- Decisiones sobre la arquitectura destino, incluidas las del apartado 13 (P01–P07) que nos afecten;
     modelo de datos y API (OpenAPI); cambios intencionados de comportamiento. -->

### 3.1. 001 · Catálogo: navegación, categorías y búsqueda

- **Decisiones:** D06 (euros, 2 decimales, HALF_UP), D07 (la migración de 001 crea también las tablas
  de 002), D08 (CSRF por cookie y errores `problem+json`), D09 a D12 (integración, App Router, compose y
  versiones). Todas en `docs/decisiones.md`.
- **Arquitectura:** monolito modular con dos módulos, `bookstore.catalogo` y `bookstore.comun`
  (abierto: errores y seguridad). Spring Modulith comprueba los límites (`ModulosTest`). El catálogo
  publica solo `api` (objetos del contrato) y `precio` (`CalculadoraPrecios`, que usará 003).
- **Modelo de datos:** `specs/001-catalogo-navegacion/data-model.md`. Las dos reglas P0 de datos están
  en la base de datos, no solo en el código:
  - RULE-014: ISBN único, precio ≥ 0 y descuento 0–100;
  - RULE-016: el disparador `categoria_dos_niveles` y un `CHECK`.
- **API:** `contracts/catalogo.openapi.yaml`, cinco lecturas públicas bajo `/api/catalogo`. Los importes
  viajan como cadenas con dos decimales calculadas en el servidor (constitución IV). El orden usa
  `COLLATE "C"` para reproducir el de Derby.
- **Cambios intencionados** (detalle en `spec.md`):
  - árbol de dos niveles en lugar de la lista plana;
  - una raíz muestra los libros de sus subcategorías (RULE-007);
  - búsqueda pública con un solo texto, por autores asociados, con `%` y `_` literales y ordenada por
    título (RULE-027, RULE-031);
  - jerarquía sin ciclos (RULE-016);
  - catálogo de solo lectura para todos (RULE-017).

### 3.2. 002 · Catálogo: ficha de libro

- **Decisiones:** D06 (importes en euros con 2 decimales y HALF_UP) y D07 (las tablas de libro,
  comentario y reseña las crea la V1 de 001). 002 solo añade su rango V10–V19:
  - V10: tabla `valoracion` (un voto de 1 a 5 por usuario y libro) y `comentario.autor_id`;
  - V11: textos legibles (ver cambios intencionados).
- **Arquitectura:** paquete `bookstore.catalogo.ficha` dentro del módulo Catálogo. Las lecturas usan
  SQL directo (`JdbcClient`), sin entidades que puedan escribir (RULE-017). El precio y el ahorro los
  calcula la `CalculadoraPrecios` de 001, ampliada con `ahorro()`.
- **API:** `contracts/ficha-libro.openapi.yaml`.
  - Tres lecturas públicas: ficha, comentarios (10 por página) y reseñas (5 por página).
  - Comentar y valorar (historia 3) esperan a la identidad de 004.
  - No existe ninguna operación de escritura sobre reseñas.
- **Cambios intencionados** (detalle en `spec.md`):
  - el ahorro se muestra (RULE-002);
  - el descuento se muestra como porcentaje y los importes en formato español (RULE-026);
  - nadie edita ni borra reseñas, tampoco el administrador, y lo rechaza el servidor (RULE-018);
  - comentar y valorar exigen sesión en el servidor (RULE-010, pendiente de 004);
  - **textos legibles:** la semilla guarda los saltos de línea como el texto «\n» y algunos caracteres
    como códigos de Windows-1252, Latin-1 o Mac Roman («\92s», «Vel\87squez»), y el legacy los
    muestra tal cual. V11 los convierte en 141 textos; títulos, autores y categorías no los tienen.

### 3.3. 003 · Carrito: artículos e importes

- **Decisiones:** D06 (el importe unitario es el precio de venta ya redondeado) y D08 (CSRF y
  `problem+json`). Seis aclaraciones (etiqueta `003-clarify`):
  - cantidad de 1 a 99;
  - una línea por libro, sumando al repetirlo;
  - carrito guardado y ligado a la sesión del navegador;
  - cantidad elegida en la ficha;
  - contador de unidades;
  - como mucho 50 líneas.
- **Arquitectura:** módulo nuevo `bookstore.carrito`, que del catálogo solo usa interfaces publicadas:
  `CatalogoConsultas` en `catalogo :: api`, para el título, la miniatura y el precio del momento, y la
  escala y el redondeo de `catalogo :: precio`. No lee tablas del catálogo; `ModulosTest` lo comprueba.
- **Propietario del carrito** (research R3): una cookie de sesión `CARRITO` opaca de 256 bits,
  `HttpOnly` y `SameSite=Lax`, con `Secure` por variable de entorno. La base de datos guarda solo su
  SHA-256, así que el carrito sobrevive a un reinicio sin que quien lea la base pueda suplantar a
  nadie.
  - **Frontera con 004:** hacer duradero el identificador, la caducidad, el usuario y la combinación al
    iniciar sesión son de 004. Es D13, confirmada por `abcb5-ua` en #4.
- **Concurrencia** (research R4):
  - el alta del carrito usa `insert … on conflict do nothing`;
  - cada cambio bloquea la fila del carrito y parte de la cantidad guardada, lo que corrige el doble
    carrito y el «+» que pisaba a otra pestaña;
  - el esquema impide dos líneas del mismo libro y cantidades fuera de 1–99.
- **Importes** (research R5): la línea guarda el importe unitario (`numeric(10,2)`). El importe de línea
  y el total no se guardan: los calcula `CalculadoraImportesCarrito`, así que el total siempre es la suma
  de lo mostrado.
- **API:** `contracts/carrito.openapi.yaml`, seis operaciones bajo `/api/carrito` que devuelven el
  carrito completo. El cliente solo envía libro y cantidad; cualquier otro campo se ignora.
- **Cambios intencionados** (detalle en `spec.md`):
  - D06: 2 × 55.1544 se mostraba 110,31 € y ahora 110,30 €;
  - cantidad de 1 a 99 (RULE-009);
  - repetir un libro suma a su línea (RULE-020);
  - «+» y «−» parten de lo guardado (RULE-021);
  - un solo carrito aunque haya doble clic (RULE-019);
  - carrito sin cuenta (RULE-010);
  - carrito guardado en la base de datos (RULE-022);
  - total 0,00 € con el carrito vacío (RULE-005).
- **Interfaz** (`abcb5-ua`; la redacta ella, T038): página `/carrito`, indicador «Mi carrito (N)» y
  `AnadirAlCarrito` (`specs/003-carrito-articulos/guia-interfaz.md`). Está integrada en #25. El botón
  en la ficha (T042) se añade cuando 002 esté en `main`.

## 4. Implementación

<!-- Recorrido por el ciclo Spec Kit de cada especificación (001–004), citando los commits relevantes
     por su identificador. -->

### 4.1. 001 · Catálogo

| Paso | Commits | Notas |
|---|---|---|
| `/speckit-specify` | `4011c74` | 19 FR, cada uno con su RULE o marcado sin regla (FR-006) |
| `/speckit-clarify` | `c7ff9f0` (etiqueta `001-clarify`) | 4 preguntas; la búsqueda por autor sale de comprobar que `AUTHORS_LIST` está vacía en `data.sql` |
| `/speckit-plan` | `640c53b` | R1–R13, modelo de datos, contrato OpenAPI y guía de validación |
| `/speckit-tasks` | `dd42d0e` | 49 tareas con responsable; las pruebas de cada regla antes de su implementación |
| `/speckit-analyze` | `38268d9` | 1 CRITICAL (C1: la simulación del frontend repite reglas) que bloquea la integración, no el desarrollo |
| Frontend (`abcb5-ua`) | `176b0d9`…`a6b2f8a` (#19, #21) | Pantallas contra el contrato con datos simulados |
| Backend (`aggg15`) | `5311134`, `b0f3ed9`, `b5bf2fb`, `cd08dec`, `c178061`, `f684f6d`, `dc43665`, `7be432f` | Las pruebas (`test(001)`) van en commits anteriores a la implementación que las satisface |
| Integración | `c3f8fa3` (#20, etiqueta `001-implementada`) | La aprobó e integró `abcb5-ua` |

- `V2__catalogo_datos.sql` no se escribe a mano: lo genera `tools/generar-datos-catalogo.py` a partir
  de `data.sql`, sin escribir en `legacy/`. Las normalizaciones van en la cabecera del fichero.
- Incidencia: la primera versión de la prueba de D07 encadenaba tres inserciones fallidas en una misma
  transacción. PostgreSQL aborta la transacción tras el primer error, así que se separó en tres pruebas.

### 4.2. 002 · Catálogo: ficha de libro (`abcb5-ua`)

| Paso | Commits | Notas |
|---|---|---|
| `/speckit-specify` | `70817fc` | 23 FR con su regla; 6 reglas P0 |
| `/speckit-clarify` | `5c6464c` (etiqueta `002-clarify`) | 5 preguntas: HALF_UP, descuento en %, ahorro visible, sesión en el servidor, media de todos los votos |
| `/speckit-plan` | `edd71d6` | R1–R8, modelo de datos, contrato OpenAPI y guía de validación |
| `/speckit-tasks` y `/speckit-analyze` | `a48823a` | 33 tareas; sin hallazgos CRITICAL ni HIGH |
| Ajustes a 001 | `7845003`, `f48890a`, `74c0df5` | D06, D07, paquete `bookstore`, id no numérico → 400; revisión de `aggg15` |
| Pruebas antes de implementar | `55b4791`, `e5d7cb2`, `a4f18c5` | RULE-014, RULE-001/002/026, ficha, listados, RULE-018 y textos legibles |
| Implementación | `53cc4e7` (V10 y ahorro), `22ca280` (API), `6e7f49f` (V11), `96df9f8` (pantalla) | Historias 1 y 2 |

- La historia 3 (comentar y valorar, T024–T029) espera a la identidad mínima de 004.
- La pantalla deja el precio de venta arriba, visible sin desplazarse en 375 px (SC-005). Tiene dos
  paginaciones independientes (`?comentarios=N` y `?resenas=N`).
- **Incidencias:**
  - Una prueba de RULE-014 encadenaba dos inserciones fallidas en la misma transacción, igual que le
    pasó a 001; se separó en dos.
  - Al revisar las capturas de Playwright aparecieron los «\n» y los «\92s» de la semilla. Se comprobó
    en el legacy en ejecución que también los muestra, y se decidió convertirlos (V11) como cambio
    intencionado.
  - Una prueba esperaba «Velázquez», pero el texto original escribe «Velásquez». Se corrigió la prueba,
    no el dato.

### 4.3. 003 · Carrito

| Paso | Commits | Notas |
|---|---|---|
| `/speckit-specify` | `c2c05ab` | 18 FR; cada uno cita su RULE o explica por qué no la tiene |
| `/speckit-clarify` | `fb1df00` (etiqueta `003-clarify`) | 4 preguntas, más las 2 decididas al especificar |
| `/speckit-plan` | `f91b1d3` | R1–R11, modelo, contrato y guía de validación |
| `/speckit-tasks` | `b2ec927`, `93f12fb` | 43 tareas en dos pistas paralelas: backend (`aggg15`) e interfaz (`abcb5-ua`), `reparto.md` |
| Backend: pruebas (`aggg15`) | `b70cbae`, `4d08468`, `8b1c07a` | Cada commit de pruebas va antes de la implementación que las satisface |
| Backend: implementación (`aggg15`) | `00270a7`, `f10d128`, `f59d16c`, `906d224`, `e4888ee`, `c56b8b4`, `e1c8e41`, `970a172`, `5e3e97b`, `904be50`, `2e87588`, `29f0ccf`, `075d5e3` | Un commit por tarea (T002–T029) |
| `/speckit-analyze` | `4ad1bd2`, `4981a30` | Sin críticos; 5 hallazgos resueltos (D13 incluida) y 1 anotado: el orden del análisis |
| Interfaz (`abcb5-ua`) | `764c04b`…`dc2458b`, integrada con `d412ab6` (#25) | Las pruebas, antes de su implementación (T018 → T024, T027 → T030, T032 y T033 → T034 y T035). La revisó `aggg15` |
| Integración | `9d78ac5` (#24, etiqueta `003-implementada`) | La aprobó e integró `abcb5-ua` |

- **Desviación de proceso:** `/speckit-analyze` se ejecutó después de implementar el backend, no antes,
  para que la interfaz pudiera empezar contra una API ya probada. El orden «prueba antes que
  implementación» de la constitución III sí se respetó: los tres commits de pruebas preceden a los
  suyos.
- **Incidencia:** `csrf()` de spring-security-test sustituye el repositorio de tokens del contexto que
  comparten las pruebas, y después de `CatalogoSoloLecturaIT` las pruebas del carrito recibían 403. Se
  cambiaron ambas para enviar el token como el navegador, con la cookie `XSRF-TOKEN` y la cabecera
  `X-XSRF-TOKEN`.
- **Incidencia:** `char(64)` no pasa la validación de esquema de Hibernate si se mapea como `varchar`;
  se declaró el tipo JDBC `CHAR`.

## 5. Pruebas

<!-- Estrategia (JUnit, Testcontainers, Playwright), cobertura de las reglas P0 (resumen de
     docs/trazabilidad.md) y comparación con el legacy en ejecución. -->

### 5.1. 001 · Catálogo

- **Backend:** 40 pruebas en `./mvnw verify`.
  - 6 unitarias: módulos y RULE-001.
  - 34 de integración con Testcontainers y `postgres:18.7-alpine3.25`: migración, RULE-016, API,
    RULE-017 y contrato OpenAPI.
- **Reglas P0 de 001:** RULE-016 y RULE-017 tienen prueba; RULE-025 está descartada. La tabla completa
  está en `docs/trazabilidad.md`.
- **Comparación con el legacy:** los valores esperados de las pruebas salen del legacy en ejecución y de
  `data.sql`: los 6 libros de «Art» y su orden, los 6 destacados, 25.22 y 26.67, y los recuentos
  60/14/23/69/70/88/60.
- **Ejecución real:** `docs/evidencias/001-quickstart.txt` recoge el quickstart contra la pila de
  `compose.yaml` (proxy, frontend, backend y PostgreSQL). Las respuestas de la API tardan menos de 10 ms
  y las páginas menos de 0,1 s (SC-005 pide menos de 1 s).
  - Las pantallas de `abcb5-ua` se probaron contra esa API sin simulación: portada, «Art», raíz 1,
    búsqueda y 404.
  - El recorrido Playwright contra la pila completa es T040.

### 5.2. 002 · Catálogo: ficha de libro

- **Backend:** 66 pruebas en `./mvnw verify` (12 unitarias y 54 de integración con Testcontainers). Las
  de 002 son:
  - `CalculadoraPreciosTest` (RULE-001, RULE-002 y RULE-026);
  - `RestriccionesLibroIT` (RULE-014);
  - `FichaLibroApiIT` (RULE-013, importes, recuentos, listados y errores);
  - `PermisosFichaIT` (RULE-018 como visitante, cliente y administrador);
  - `TextosLegiblesIT` (V11).
- **Frontend:** `formato.test.ts` (RULE-026) y `fecha.test.ts`. `e2e/ficha-libro.spec.ts` tiene 6
  recorridos × 3 anchos contra la pila completa, con axe y capturas.
- **Reglas P0 de 002:** 5 de 6 tienen prueba (RULE-001, RULE-013, RULE-014, RULE-018 y RULE-026).
  RULE-010 espera a la historia 3. La tabla completa está en `docs/trazabilidad.md`.
- **Comparación con el legacy:** `docs/evidencias/002-comparar-legacy.py` recorre los 60 libros en el
  legacy en ejecución y en la pila nueva. Coinciden **60 de 60** en precio de lista, descuento, precio
  de venta, categoría y recuentos de comentarios y reseñas, incluidos 63,075 → 63,08 y 55,1544 → 55,15.
- **Ejecución real:** `docs/evidencias/002-pruebas.txt`.

### 5.3. 003 · Carrito

- **Backend:** `./mvnw verify` ejecuta 90 pruebas, 11 unitarias y 79 de integración (con las de 001).
  Las de 003 son:
  - **Unitarias:** `CalculadoraImportesCarritoTest` (RULE-004, RULE-005 y RULE-026) e
    `ImportesPropiedadesTest`, que genera 100 carritos al azar con semilla fija y comprueba el total
    contra un oráculo en céntimos enteros (SC-001).
  - **Integración** (Testcontainers):
    - esquema V20;
    - añadir, con importes, límites, orden y precio congelado;
    - cantidades;
    - aislamiento y CSRF;
    - contrato;
    - concurrencia con peticiones HTTP reales: 10 altas simultáneas dejan un carrito, y dos «+» a la
      vez suman 2.
- **Reglas P0 de 003:** las 9 tienen prueba con su nombre (`docs/trazabilidad.md`).
- **Comparación con el legacy:** los valores esperados salen de la revisión de §2.3, hecha con el
  legacy en ejecución, y de D06 (el caso de 110,31 €):
  - 26,67 € y 63,08 € por unidad;
  - 2 × 55.1544, que el legacy mostraba como 110,31 €;
  - −3, que creaba una línea de −35,06 €;
  - dos líneas de 63,08 € que sumaban 126,15 €;
  - el libro repetido en otra línea;
  - el total vacío.

  Cada diferencia figura como «Cambio intencionado» en la especificación.
- **Ejecución real:** `docs/evidencias/003-quickstart.txt`, generado con `tools/quickstart-003.sh`
  contra la pila de compose:
  - todo el recorrido de la API;
  - el reinicio del backend con el mismo carrito;
  - ninguna línea duplicada en la base de datos;
  - solo hashes de 64 caracteres;
  - tiempos medios de 5–7 ms por operación (SC-002 pide menos de 1 s).
- **Interfaz** (`abcb5-ua`; la redacta ella, T038): Vitest y el recorrido Playwright con axe en 375,
  768 y 1280 px (SC-006). En la revisión de #25 pasaron 29 pruebas de Vitest y los 15 recorridos de
  `carrito.spec.ts` contra una pila desechable. Desde la integración, la CI de `main` los ejecuta
  contra la pila de compose.

## 6. Despliegue

<!-- Servicios de Docker Compose, configuración por variables de entorno, migración de datos con Flyway
     e instrucciones de arranque en una máquina limpia. -->

## 7. Planificación

### 7.1. Reparto

El reparto está en [agrupamiento](agrupamiento.md):
- dos especificaciones por persona (tabla de la introducción);
- cada PR la revisa el otro integrante;
- la «Propuesta de reequilibrio del trabajo», acordada en #17 el 2026-12-10.

La propuesta de reequilibrio se hizo porque, antes de F3, casi todo el trabajo común lo había hecho
`aggg15`. Por eso dividió el esqueleto de 001 y pasó a `abcb5-ua`:
- el frontend base;
- `compose.yaml`;
- Playwright;
- las pantallas de 001;
- la dirección de F6.

Cada fase tiene su hito y su issue en GitHub (#8–#11 y #1–#5).

### 7.2. Cronología

| Fecha | Hecho |
|---|---|
| 2026-11-25 | Estructura del repositorio y Spec Kit (`822fcef`); segundo módulo elegido (D02) |
| 2026-11-27 | Plan de trabajo por fases (`6babb2b`) |
| 2026-12-03 | Reparto acordado; sin atribución a Claude en commits y PR (`e4c51da`, integrado en #6) |
| 2026-12-09 | Fase 1 revisada y etiquetada `v0-analisis` (#7); acuerdo de reparto en `main` (#12) |
| 2026-12-10 | Constitución 1.0.0 (#15) y reequilibrio (#17) |
| 2026-12-10 | 001: frontend base (#19), pantallas (#21), compose y Playwright (#22) e integración → `001-implementada` (#20) |
| 2026-12-10 | 003: interfaz (#25) e integración → `003-implementada` (#24) |
| 2026-12-10 | 002 integrada → `002-implementada` (#18); 004 aclarada (`004-clarify`) y en desarrollo |
| 15/01/2027 (aprox., confirmar en Moodle) | Entrega |

### 7.3. Esfuerzo real por integrante

**Datos objetivos de `main` a 2026-12-10** (sin commits de merge; las PR abiertas no cuentan):

| | `aggg15` | `abcb5-ua` |
|---|---|---|
| Commits | 79 | 30 |
| Líneas escritas | 16.849 | 3.963 |
| Líneas generadas | 10.032 | 8.780 |
| PR abiertas como autor | 10 | 6 |
| PR de otro revisadas | 6 | 9 |
| Horas | 15–20 h (estimadas) | 58 h (estimadas) |

Las líneas generadas son:
- la salida del plugin en `analysis/`;
- `package-lock.json`;
- `V2__catalogo_datos.sql`, que genera `tools/generar-datos-catalogo.py`;
- las evidencias.

Las líneas se cuentan con `git log --numstat`. Las PR y las revisiones salen de GitHub.

Según el enunciado, la parte individual valora la autoría real: commits, especificaciones de las que
se es responsable y revisiones hechas al compañero.

## 8. Conclusiones

<!-- Valoración del plugin y de Spec Kit, limitaciones y uso responsable de la IA. -->

**Valoración de `aggg15`** (001, 003, empaquetado y revisiones):

- **El plugin acierta en lo estructural y se equivoca en los detalles que importan.**
  - En la revisión de §2.3 se confirmaron 13 reglas P0 y hubo que corregir 3. Las correcciones solo
    aparecieron al leer el descriptor y ejecutar el legacy.
  - En 003, la revisión humana encontró conductas que ninguna regla decía en voz alta: el legacy acepta
    las cantidades 0 y −3 y multiplica sin redondear (110,31 €). En la especificación pasaron a ser
    cambios intencionados (FR-003 y D06), no copias del defecto.
- **Spec Kit funciona mejor con contratos que con conversaciones.**
  - En 003, el contrato OpenAPI y `guia-interfaz.md` permitieron dividir las tareas en dos pistas
    paralelas (`reparto.md`): la interfaz se integró (#25) contra una API ya probada, sin cambiar el
    contrato.
  - La desviación también enseña algo: `/speckit-analyze` se ejecutó después del backend, y sus
    hallazgos obligaron a retocar FR y contrato con el código ya hecho (4.3). Ejecutarlo antes de
    implementar habría sido más barato.
- **Los fallos que se escaparon eran de comprobar lo que no se entrega.**
  - Las pruebas con `csrf()` pasaban solas y rompían las del carrito al juntarse (001 → 003 → 002).
  - La comprobación del historial del script de los zip miraba el clon, no el zip, y en Windows el zip
    salía sin `.git` (#27).
  - El filtro de redirección de 004 pasaba sus pruebas, pero el navegador salía de la tienda con
    `/<TAB>/` (#30).

  Los tres los encontró la revisión cruzada, ejecutando contra el artefacto real: la pila completa,
  el zip generado y el navegador.
- **Uso responsable de la IA.**
  - El agente propuso, redactó y ejecutó; las decisiones las tomaron las personas: aprobar, integrar,
    el reparto y los cambios intencionados.
  - Cada revisión lleva escritas las pruebas que se ejecutaron de verdad y la firma «a petición de»
    quien la pidió.
  - Cuando el agente se equivocó (un README hecho sobre una tarea de `abcb5-ua`, una prueba que no
    cargaba las funciones en el bash de macOS), se dijo en la PR y se corrigió antes de integrar.

## Anexos

### A. Prompts más relevantes

**Fase 1** (`aggg15`; el `map`, asignado a `abcb5-ua`, se ejecutó desde esta cuenta, como recoge el [agrupamiento](agrupamiento.md)): cada comando se ejecutó una
vez, con el argumento `BookStore`:
- `/code-modernization:modernize-assess`;
- `/code-modernization:modernize-map`;
- `/code-modernization:modernize-extract-rules`, limitado a Catálogo y Carrito.

**Spec Kit de 001 y 003** (`aggg15`):
- **`/speckit-specify`:** recibió el texto que se reproduce abajo.
- **`clarify`, `plan`, `tasks`, `analyze` e `implement`:** se lanzaron sin argumentos. El contexto lo
  dan:
  - `CLAUDE.md`;
  - la constitución;
  - `analysis/BookStore/*` y `docs/`.

**`/speckit-specify` de 001:**

> Número 001, nombre corto catalogo-navegacion. Especificación 001 · Catálogo: navegación, categorías y
> búsqueda (issue #2, responsable aggg15, revisa abcb5-ua). Alcance según docs/agrupamiento.md: inicio,
> libros destacados, categorías con jerarquía padre/hija y categorías relacionadas, listado de libros
> por categoría y búsqueda. Incluye el esqueleto común (backend, frontend, compose) y la migración
> Flyway del catálogo (rango V1–V9), pero la especificación describe solo qué y por qué. Entradas:
> analysis/BookStore/BUSINESS_RULES.md (reglas de Catálogo: P0 RULE-016, RULE-017, RULE-025; además
> RULE-007, RULE-015, RULE-024, RULE-027, RULE-028, RULE-030, RULE-031), flujos de
> analysis/BookStore/topology.json, docs/decisiones.md (O04, O05, P01, P06, P07) y docs/memoria.md §2.3
> (revisión de las P0). Cada FR cita su RULE; los cambios deliberados respecto al legacy se marcan
> «Cambio intencionado».

**`/speckit-specify` de 003:**

> Número 003, nombre corto carrito-articulos. Especificación 003 · Carrito: artículos e importes (issue
> #4, responsable aggg15, revisa abcb5-ua). Alcance según docs/agrupamiento.md: añadir libros al
> carrito, modificar cantidades (incluidos «+» y «−»), quitar artículos, importes de cada línea y total
> calculados en el servidor con BigDecimal. La persistencia del carrito por usuario o visitante, la
> expiración y la combinación al iniciar sesión son de 004 (abcb5-ua): 003 describe el carrito de la
> sesión actual del visitante. Entradas: analysis/BookStore/BUSINESS_RULES.md (P0 RULE-004, RULE-005,
> RULE-009, RULE-019, RULE-020, RULE-021, RULE-022, RULE-026; además RULE-001 y RULE-029),
> docs/memoria.md §2.3 (revisión humana de las P0 de 003: 0 y −3 aceptados, línea nueva al repetir el
> libro, «+»/«−» parten de la cantidad mostrada, € 0.00 con carrito vacío), docs/decisiones.md (D06:
> euros, 2 decimales HALF_UP, el precio de venta redondeado es el importe unitario en 003; 2×55.1544
> mostraba 110.31 y ahora 110.30; D08 CSRF y problem+json) y el contrato de 001 (precio de venta,
> LibroResumen). Cada FR cita su RULE; los cambios deliberados respecto al legacy se marcan «Cambio
> intencionado».

Los prompts de 002 y 004 los añade `abcb5-ua`.

### B. Incidencias de 001 y 003 y cómo se resolvieron

| Incidencia | Causa | Solución | Dónde |
|---|---|---|---|
| El backend no compilaba en local («release version 25 not supported») | El JDK por defecto de la máquina era el 21 | Compilar con un JDK ≥ 25 (`JAVA_HOME`); la CI y las imágenes usan Temurin 25 | 001, D12 |
| Tres pruebas de restricciones fallaban juntas | PostgreSQL aborta la transacción tras el primer error | Una prueba por restricción | 001, D07 |
| Las pruebas del carrito daban 403 después de las de Catálogo | `csrf()` de spring-security-test sustituye el repositorio de tokens del contexto compartido | Enviar el token como el navegador: cookie `XSRF-TOKEN` y cabecera `X-XSRF-TOKEN`. Volvió a aparecer al juntar 002 con 003 y se pidió el mismo cambio en #18 | 003 (4.3); revisión de #18 |
| La validación de esquema de Hibernate rechazaba `char(64)` | La columna se mapeaba como `varchar` | Tipo JDBC `CHAR` en la entidad | 003, `Carrito.java` |
| `ContratoOpenApiIT` de 001 falló al añadir el carrito | Esperaba la lista exacta de operaciones | `hasItems`: comprueba las de 001 y admite otras | 003 |
| El guion de validación de 003 escribía importes con coma | `printf` usa la configuración regional de la máquina | `LC_NUMERIC=C` en `tools/quickstart-003.sh` | 003, T036 |
| `/speckit-analyze` de 003 se ejecutó después del backend | Se priorizó que la interfaz pudiera empezar contra una API probada | Anotado como desviación; las pruebas sí precedieron a la implementación | 003 (4.3) |
