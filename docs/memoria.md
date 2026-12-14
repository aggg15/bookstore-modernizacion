# Memoria · Práctica SDD Parte II · Modernización de BookStore

## Portada

- Grupo: G27
- Integrantes: Antonio García Gómez · `aggg15` — Ana Bernabeu Castillo · `abcb5-ua`
- Módulos: Catálogo y Carrito
- Fecha: diciembre de 2026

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
| `004-implementada` | `b6c5541` | 2026-12-12 | 004 integrada en `main` (#30) |

La historia 3 de 002 (comentar y valorar) necesitaba la identidad de 004. Se integró después de la
etiqueta `002-implementada`, en #31.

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

`analysis/BookStore/ASSESSMENT.md` (2026-12-03, `324669f`) describe un monolito pequeño pero de riesgo
alto:
- **Generado, y sin su fuente.** La aplicación la generó WebRatio 7.2.18 y no está el modelo original. El
  comportamiento está repartido entre 553 descriptores, vistas SQL y 8 scripts Groovy.
- **Pila sin soporte:** Struts 1.3.10, Hibernate 3.5.6 y 86 JAR sin gestor de dependencias.
- **Sin pruebas ni telemetría.** La única referencia del comportamiento es la aplicación en ejecución.

**Dominios.** El assessment separa ocho. Los seis primeros son los seis módulos de la arquitectura
destino: Catálogo, Carrito, Pedidos, Identidad, Administración e Informes. Los otros dos,
inicialización de datos y plataforma, son técnicos: Flyway sustituye al primero y el segundo no se migra.

**Patrón recomendado.** Recomienda reconstruir (*Rebuild*), no actualizar, y coincide con la
reconstrucción que pide la práctica. Sin el modelo no hay de dónde regenerar el código, y la lógica
declarativa no es código que se pueda migrar.

**Deuda y seguridad que llegaron a las especificaciones:**

| Hallazgo | Qué se hizo |
|---|---|
| Importes en `double` (deuda 1, SEC-024) | `numeric` y `BigDecimal`, escala 2 y HALF_UP (D06) |
| Cantidad y descuento sin rango (SEC-010) | Cantidad de 1 a 99 (003 FR-003) y descuento de 0 a 100 en la base de datos (D07) |
| Comodines sin escapar en la búsqueda (SEC-020) | `%` se busca como texto (001) |
| Contraseñas en claro y cuentas demo (SEC-002, SEC-005) | Las cuentas no se migran (D15); las de prueba usan bcrypt (D17) |
| Login sin límite de intentos (SEC-012) | Bloqueo tras 5 fallos seguidos (004 FR-011) |
| Trazas en las páginas de error (SEC-015) | Errores `problem+json` (D08) |
| Carrito en memoria de sesión (deuda 3) | Carrito guardado en PostgreSQL (D13, D14) |

**Valoración crítica:**
- **Fiable en lo que se puede contar.** Al redactar este apartado (2026-12-14) se recontaron en
  `legacy/BookStore` los descriptores, los JAR, los scripts Groovy, los 12 mapeos de Hibernate, las 15
  tablas y las 9 vistas de `structure.sql`, y coinciden.
- **Se queda corto en el comportamiento.** Avisa de que el carrito vive en la sesión, pero no de que
  sobrevive al «Logout» ni de que «+» parte de la cantidad mostrada. Las dos cosas se comprobaron al
  revisar las reglas con la aplicación en ejecución (§2.3).
- **Los CVE no están confirmados con una herramienta.** El propio informe dice que son conocimiento del
  auditor y pide contrastarlos con OWASP Dependency-Check. No se hizo: esa pila no pasa a la aplicación
  nueva.
- **El índice de tamaño no es una estimación.** Según el informe, solo sirve para comparar sistemas.

### 2.2. Mapa del sistema y piezas de cada módulo

El mapa (`bde79d5`) está en `topology.json` y se consulta en `TOPOLOGY.html`. Tiene 62 piezas, 31
almacenes de datos, 196 relaciones (92 lecturas, 43 escrituras, 31 llamadas y 30 despachos), 15 puntos
de entrada y 4 flujos de negocio, sin ningún destino por resolver. Los diagramas son
`ARCHITECTURE.mmd`, `call-graph.mmd`, `data-lineage.mmd` y `critical-path.mmd`.

**Piezas de los dos módulos que se modernizan:**

| Módulo · especificación | JSP | Descriptores y scripts | Entidades y tablas |
|---|---|---|---|
| Catálogo · 001 | `page14` (inicio), `page16` (categorías relacionadas) | `hinu1`, `hinu3` (categorías), `pwu7` (destacados), `pwu8`, `pwu11` (listados); la búsqueda sale de `pwu3` y `pwu15`, de Administración | `Book`, `Category`, `Author`: `BOOK`, `CATEGORY`, `CATEGORY_RELATED_CATEGORY`, `AUTHOR`, `BOOK_AUTHOR` y la vista `BOOK_PRICE_VIEW` |
| Catálogo · 002 | `page21` (ficha), `page74_miu10` (comentar), `page69_miu15` (reseñas) | `dau3` (datos), `pwu5` (comentarios), `pwu6` (autores), `enu12` y `opm1` con `setratings.groovy` (valorar), `enu21` y `cru8` (comentar) | Las de 001, más `Comment` y `EditorialReview`: `COMMENT`, `EDITORIAL_REVIEW` y las vistas `BOOK_SAVING_VIEW`, `BOOK_COMMENTS_VIEW` y `BOOK_REWIEWS_VIEW` |
| Carrito · 003 | `page4` (añadir), `page2_miu13` (carrito) | `enu2` (cantidad), `opm14` con `seu20`, `oln103` y `cru7` (añadir), `pwu10` y `dau6` (líneas y total), `opm13` con `addORremovefromcart.groovy` («+» y «−») | `Cart`, `CartItem`: `CART`, `CART_ITEM` y las vistas `CART_ITEM_PARTIAL_AMOUNT_VIEW` y `CART_TOTAL_AMOUNT_VIEW`, en H2 |
| Carrito · 004 | Las de 003 y la cabecera | `inn11` y `cru6` (crear el carrito), `lgu3`, `lou2` y `lou4` (entrar y salir) | `session_vdb` (H2 en memoria, por sesión) y `USER` |

**Qué aportó al diseño:**
- **Frontera Catálogo–Carrito.** Para añadir, el carrito solo lee del catálogo `BOOK` y
  `BOOK_PRICE_VIEW`. En la aplicación nueva lo hace por una interfaz publicada, `catalogo :: api`.
- **Frontera Carrito–Pedidos.** `opg6` («Save Order») crea el pedido en Derby y borra el carrito en H2
  en el mismo grupo de operaciones. Por ahí se corta: «Confirm» queda fuera (D20).
- **`BOOK` es la tabla más acoplada:** 6 piezas escriben en ella y 19 la leen. Una de las que escriben
  es la valoración pública, que guarda la nota en el propio libro. En la aplicación nueva, los votos van
  en su tabla, `valoracion`.
- **Nombres que engañan.** «Save Cart» añade una línea en `page4` y confirma el pedido en `page2`.
  `page72` se llama «Cart», pero imprime un pedido.

**Límites:**
- El mapa es estático. Su camino crítico empieza en el inicio de sesión, pero una petición directa a
  `page4` añade al carrito sin sesión (RULE-010, §2.3).
- `page66`, que lista los demás libros de un autor, no tiene pantalla equivalente en la aplicación
  nueva. Los libros de un autor se encuentran con la búsqueda de 001.

**Alcance de `extract-rules`** (`5026f1c`): Catálogo y Carrito, más el precio y el ahorro, la jerarquía
y la baja de categorías, la búsqueda y el acceso a Administración. Son 107 ficheros y unas 4.800 líneas
de descriptores, Groovy y SQL. Dio 31 reglas, 16 de ellas P0.

### 2.3. Revisión de las reglas extraídas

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

Las cuatro especificaciones comparten arquitectura: un monolito modular en Spring Boot con dos módulos de
negocio (Catálogo y Carrito), una API REST con contrato OpenAPI, PostgreSQL con Flyway y una interfaz en
Next.js, todo detrás de un proxy. Cada especificación tiene su `plan.md`, `research.md`, `data-model.md` y
`contracts/`.

Las decisiones que `arquitectura-destino.md` deja abiertas en su apartado 13 están cerradas
([decisiones](decisiones.md)):

| Decisión pendiente | Qué se decidió | Registro |
|---|---|---|
| P01 · Next.js o React con Vite | Next.js (App Router) con componentes de servidor; cada pantalla tiene su dirección | D10 |
| P02 · Alcance de pedidos e informes | No se modernizan: no hay «Confirmar pedido» ni operación de pedido | D20 |
| P03 · Carritos de visitantes | Caducan a los 30 días sin cambios y se combinan con el de la cuenta al iniciar sesión | D14 |
| P04 · Moneda y redondeo | Euros con 2 decimales y HALF_UP; las líneas y el total parten del precio ya redondeado | D06 |
| P05 · Usuarios y credenciales | Las cuentas del legacy no se migran; hay cuentas de prueba con bcrypt | D15 |
| P06 · Entorno y copias de seguridad | Docker Compose con comprobaciones de salud; sin copias: los datos los regenera Flyway | D11 |
| P07 · Versiones | Fijadas en el plan de 001 | D12 |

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
  - Dos escrituras de la historia 3: `crearComentario` (`POST …/comentarios`, 201) y `valorarLibro`
    (`PUT …/valoracion`, devuelve la media nueva). Usan la sesión de 004 (D16).
  - No existe ninguna operación de escritura sobre reseñas.
- **Historia 3, comentar y valorar** (rama `002-historia-3`, #31):
  - **Sin migración propia:** las FK de `valoracion` y `comentario` a `usuario` van en V30 de 004 (D19),
    porque la tabla `usuario` nace allí.
  - **Sesión en el servidor:** las dos rutas están en `permitAll`, y el controlador exige el `Cliente` de
    la sesión en cada petición. Sin sesión responde 401 «Inicia sesión para continuar», y sin token CSRF
    responde 403. Con `authenticated()`, el punto de entrada común habría respondido 403, y el contrato
    pide 401.
  - **Escrituras con SQL directo** (`FichaEscrituras`), como las lecturas:
    - el comentario guarda `now()` del servidor y el autor;
    - el voto es un `insert … on conflict (libro_id, usuario_id) do update`, es decir, un voto por
      cliente que se puede cambiar (RULE-006).
  - **Interfaz:** `ParticipacionLibro` pregunta por la sesión desde el navegador, porque la cookie es
    `HttpOnly`.
    - **Visitante:** ve «Inicia sesión para comentar o valorar», que vuelve a la ficha.
    - **Cliente:** ve `FormularioValoracion` (radios 1–5 en un `fieldset`) y `FormularioComentario`
      (1–10.000 caracteres).
    - **Resultado:** se anuncia con `role="status"` y los errores con `role="alert"`.
- **Cambios intencionados** (detalle en `spec.md`):
  - el ahorro se muestra (RULE-002);
  - el descuento se muestra como porcentaje y los importes en formato español (RULE-026);
  - nadie edita ni borra reseñas, tampoco el administrador, y lo rechaza el servidor (RULE-018);
  - comentar y valorar exigen sesión en el servidor (RULE-010), y se guarda el autor del comentario,
    que no se publica (RULE-012);
  - la media es la de todos los votos, uno por cliente, y no la semisuma con la nota anterior del
    legacy (RULE-006); el valor de 1 a 5 se valida en el servidor (RULE-011);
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
- **Interfaz** (`abcb5-ua`, según `specs/003-carrito-articulos/guia-interfaz.md` y `reparto.md`):
  - `lib/carrito.ts`: el cliente de la API, con los tipos del contrato. Pide el token CSRF antes de la
    primera escritura y emite un evento al cambiar el carrito.
  - **Página `/carrito`:** tabla con las líneas en orden de alta. Cada línea tiene «−», «+», un campo de
    cantidad (1–99) y «Quitar». Los importes y el total vienen siempre del servidor, y el carrito vacío
    muestra 0,00 € y un enlace al catálogo.
  - **Indicador «Mi carrito (N)»** en la cabecera: solo aparece con líneas y cuenta unidades
    (RULE-029).
  - **`AnadirAlCarrito`:** cantidad inicial 1 y botón bloqueado mientras se envía. Se coloca en el hueco
    que deja la ficha de 002 junto al precio (FR-011 de 002, T042, #29).
  - **Accesibilidad:** cada botón nombra su libro («Añadir una unidad de …»), y los cambios se anuncian
    con `role="status"`.

### 3.4. 004 · Carrito persistente e identidad mínima (`abcb5-ua`)

- **Decisiones:**
  - **D13**, frontera con 003: 004 hace duradero el identificador del visitante y añade la caducidad,
    la cuenta y la combinación.
  - **D14** (P03), caducidad: el carrito de visitante caduca a los 30 días sin cambios, y el de una
    cuenta no caduca.
  - **D15** (P05): las cuentas del legacy no se migran.
  - **D16–D20**, tomadas al planificar (`docs/decisiones.md`):
    - **D16:** sesión propia con la cookie `SESION` y su SHA-256 en la tabla `sesion`. Es coherente con
      la API `STATELESS` y con la cookie `CARRITO`.
    - **D17:** cuentas de prueba `cliente1`–`cliente9` creadas al arrancar desde variables de entorno,
      con bcrypt.
    - **D18:** la identidad vive en `bookstore.comun.identidad`, porque no es un tercer módulo.
    - **D19:** las FK de las valoraciones y los comentarios de 002 van en V30.
    - **D20** (cierra P02): no hay «Confirmar pedido», porque los pedidos quedan fuera de alcance.
- **Modelo** (V30):
  - tablas `usuario` (hash bcrypt, intentos fallidos, bloqueo) y `sesion` (SHA-256 del token y
    `ultimo_uso`);
  - `carrito` pasa a tener exactamente un dueño: `propietario_hash` o `usuario_id`, con
    `check ((propietario_hash is null) <> (usuario_id is null))`, más `actualizado_en`.
  - En el código, el dueño es un tipo cerrado, `Propietario = Visitante(hash) | Cuenta(usuarioId)`.
- **Sesión:**
  - **Cookie `SESION`:** `HttpOnly`, `SameSite=Lax`, `Path=/api`, sin `Max-Age`, así que se pierde al
    cerrar el navegador.
  - **Inactividad:** 30 minutos, que se comprueban y renuevan en la misma sentencia SQL.
  - **Inicio de sesión:**
    - una sola respuesta 401 «Usuario o contraseña incorrectos»;
    - bloqueo de 15 minutos tras 5 fallos;
    - un bcrypt de relleno con usuarios inexistentes, para que el tiempo no delate qué cuentas existen.
  - **Cierre de sesión:** borra la sesión y deja el navegador como un visitante nuevo. Corrige el
    defecto de RULE-022: en el legacy, el siguiente usuario veía el carrito anterior.
- **Combinación al iniciar sesión** (RULE-019, `CombinacionCarritos`):
  - bloquea primero el carrito de la cuenta y después el del visitante, siempre en ese orden para evitar
    interbloqueos;
  - suma las cantidades y conserva el precio de la cuenta;
  - si una línea pasa de 99, la deja en 99 con un aviso;
  - con 50 líneas, las sobrantes no entran y se avisa;
  - por último, borra el carrito del visitante.
- **Caducidad:** la cookie `CARRITO` dura 30 días y se reemite en cada cambio. Un carrito de visitante
  caducado se borra al acceder a él y, además, cada hora con `@Scheduled`.
- **API:** `contracts/sesion.openapi.yaml`, con `GET`, `POST` y `DELETE /api/sesion`. El carrito sigue en
  `contracts/carrito.openapi.yaml` de 003; ahora es el de la cuenta cuando hay sesión.
- **Interfaz:**
  - `/iniciar-sesion` (`noindex`) vuelve a la página de partida; solo se aceptan rutas internas
    (`destinoSeguro`);
  - la cabecera muestra «Hola, clienteN» y «Cerrar sesión»;
  - los avisos de la combinación se muestran con `role="status"`.
- **Cambios intencionados** (detalle en `spec.md`):
  - el carrito sobrevive al cierre del navegador (RULE-022);
  - el carrito es de la cuenta y no de la sesión HTTP (RULE-019);
  - cerrar sesión deja un visitante nuevo;
  - las contraseñas se guardan con bcrypt y no en claro, porque las cuentas del legacy no se migran.

## 4. Implementación

Cada especificación siguió el ciclo de Spec Kit en su rama, con una PR revisada por el otro integrante. Los
commits citan la especificación y la tarea, así que se puede ir de una regla a su código: la tabla «De la regla
al commit» de [trazabilidad](trazabilidad.md) lo recoge para todas las reglas modernizadas.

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
| Implementación | `53cc4e7` (V10 y ahorro), `22ca280` (API), `6e7f49f` (V11), `96df9f8` (pantalla) | Historias 1 y 2; integradas en `main` con la etiqueta `002-implementada` (#18) |
| Historia 3: pruebas | `bc624fd`, `55800cd`, `a6ad9c9` | `test(002)` antes de la implementación: RULE-010 (401 sin sesión y 403 sin CSRF), RULE-006, RULE-011, RULE-012 y el contrato |
| Historia 3: implementación | `b55fbeb` (API), `0f0ae7d` (formularios), `de69d2a` (trazabilidad y evidencias) | Sobre la identidad de 004 (#31, apilada sobre #30) |

- La historia 3 (T024–T029) se hizo cuando existió la identidad mínima de 004. No añade migraciones:
  las FK a `usuario` van en V30 (D19).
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
  - **Historia 3:** el error de un texto vacío salía con el campo `nuevo`, el nombre del parámetro, en
    lugar de `texto`. La causa es que el controlador tiene restricciones en la ruta, así que Spring
    valida por método y no por cuerpo. `ManejadorErrores` toma ahora los campos del cuerpo validado.
  - **Historia 3:** la prueba de la fecha del servidor comparaba un `Timestamp` de JDBC con un
    `Instant`. Se compara en SQL (`creado_en > ?`).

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
| Interfaz (`abcb5-ua`) | Pruebas `9a1360d`, `1a66d3c`, `d041da5`; implementación `764c04b`, `7f2dfce`, `75f4875`, `c6febaa`, `5c82112`, `658b6ba` (#25) | Rama `003-frontend-carrito`, integrada en `003-carrito-articulos` por `aggg15` |
| «Añadir al carrito» en la ficha (`abcb5-ua`) | `8c55623` (prueba), `7979f76`, `6b0c0b0` (#29) | T042, cuando 002 estuvo en `main` |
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

### 4.4. 004 · Carrito persistente (`abcb5-ua`)

| Paso | Commits | Notas |
|---|---|---|
| `/speckit-specify` | `5d78c8c`, `61210e1` | FR con su RULE; P02, P03 y P05 abiertas |
| `/speckit-clarify` | `8ab6924` (etiqueta `004-clarify`), `4181af1` | Caducidad de 30 días, solo cuentas de prueba, suma con el precio de la cuenta, sesión de 30 minutos y vuelta a la página → D14 y D15 |
| `/speckit-plan` | `c873627`, `d90892f` | R1–R11, modelo de datos, contrato de sesión y guía de validación; D16–D19 |
| `/speckit-tasks` | `a8e30a1` | 33 tareas; las pruebas de RULE-019 y RULE-022 antes de su implementación |
| `/speckit-analyze` | `c09ced3`, `52f31b2` | Antes de implementar y sin críticos; F1, U1 y C1 aplicados |
| Base | `37cae07`, `fe829f5`, `e1625c3`, `38217f5` | Variables, V30, cuentas de prueba y refactorización del carrito a `Propietario` |
| Pruebas antes de implementar | `a26207c`, `9b4847c`, `9cfb956`, `98bedd2`, `3ffd825`, `3456f9f`, `047830b` | Cada `test(004)` precede al `feat(004)` que lo satisface |
| Implementación | `10d96af` (caducidad), `3f3c37f` (sesión), `ad6f607` (combinación), `8b77ecb` (cerrar sesión), `70d87b4` (interfaz), `efba182` (CSRF) | T009–T027 |
| Cierre | `ef945e6`, `a620600` | Trazabilidad, evidencias y D20; PR #30 |

- **Incidencia, el token CSRF rotaba en cada petición con sesión.**
  - **Causa:** con `STATELESS`, el `SessionManagementFilter` de Spring Security 7.2 usa un repositorio
    de contexto nulo. Por eso trata cada petición autenticada por un filtro como un inicio de sesión
    nuevo y llama a la estrategia de CSRF, que cambia el token.
  - **Síntoma:** dos peticiones seguidas del navegador fallaban con 403.
  - **Solución:** se escribió primero la prueba (`047830b`, «FR-012 con sesión, el token CSRF no cambia
    en cada petición»). Después, el contexto se guarda por petición (`RequestAttributeSecurityContextRepository`)
    y `FiltroSesion` lo registra (`efba182`).
- **Incidencia:** `AislamientoCarritoIT` de 003 comprobaba que la cookie `CARRITO` no tenía `Max-Age`.
  Ahora dura 30 días, así que se actualizó citando D13: es un cambio intencionado de 004, no una
  regresión.
- **Incidencia:** la prueba del límite de 50 líneas veía una entidad desfasada, porque las pruebas
  MockMvc comparten el `EntityManager` con su transacción. Las 50 líneas se preparan por la API
  (`223d9ba`).
- **Incidencia:** con la pila cargada, el recorrido de combinar superaba el tiempo por defecto de
  Playwright. Se marcó `test.slow()` (`6189f5d`).
- **Incidencia:** los avisos de la combinación dejaban un `role="status"` vacío que confundía al
  recorrido de 001. Ahora solo se pinta cuando hay avisos (`e0f0699`).

## 5. Pruebas

**Estrategia.** Cada regla se prueba en el nivel más bajo que la demuestra, y las pruebas llevan su RULE en el
nombre visible:

| Nivel | Herramienta | Qué comprueba |
|---|---|---|
| Unitario | JUnit y Vitest | Cálculo y redondeo de importes, formato español y componentes |
| Integración | JUnit con Testcontainers y PostgreSQL 18 | Migraciones, API, permisos, CSRF, contrato OpenAPI y concurrencia |
| Recorrido | Playwright a 375, 768 y 1280 px, con axe | Historias de usuario contra la pila de compose |
| Comparación | Guiones de `docs/evidencias/` | Mismos valores que el legacy en ejecución, o diferencia justificada |

- **Origen de los valores esperados:** el legacy en ejecución y `data.sql`, no el código nuevo.
- **Orden:** en las P0, la prueba va antes que la implementación que la completa. En 003, el esquema, las
  entidades y la cookie (T007, T010 y T011) son la base común y van antes que las pruebas de la API.
- **CI:** cada PR ejecuta todo lo anterior salvo la comparación, y comprueba la matriz con
  `tools/comprobar-trazabilidad.py`.

**Cobertura de reglas P0.** Hay 16: 15 tienen prueba automática y 1 (RULE-025, baja de categorías) está
descartada porque es de Administración. Una regla puede contar en más de una especificación:

| Especificación | P0 | Con prueba | Descartadas |
|---|---|---|---|
| 001 | 3 (RULE-016, RULE-017, RULE-025) | 2 | 1 (RULE-025) |
| 002 | 6 (RULE-001, 010, 013, 014, 018, 026) | 6 | 0 |
| 003 | 9 (RULE-004, 005, 009, 010, 019, 020, 021, 022, 026) | 9 | 0 |
| 004 | 2 (RULE-019, RULE-022; RULE-010 de 003 sigue cubierta) | 2 | 0 |

**Estado final.** En la CI de `main` (`1aec42e`, 2026-12-14) pasan 165 pruebas de backend (17 unitarias y 148 de
integración) y 69 de Vitest. Las cifras de los apartados siguientes son las que había al cerrar cada
especificación. De los 96 recorridos de Playwright contra la pila, 6 se omiten porque solo se ejecutan con el
doble de la API. Los otros 90 pasan sin reintentos. Antes se corrigieron dos pruebas inestables, que no esperaban
lo suficiente: la del título de la ficha (#36) y la de «Mi carrito» de RULE-029 (#39).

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
- **Historia 3** (rama `002-historia-3`; `./mvnw verify` con 17 pruebas unitarias y 148 de integración
  en verde):
  - **Backend:**
    - `PermisosFichaIT` («RULE-010 sin sesión no se puede comentar ni valorar, aunque se llame
      directamente a la API», «RULE-010 con sesión pero sin token CSRF…»);
    - `ComentariosValoracionesIT` (7 pruebas de RULE-012, RULE-011 y RULE-006: 4.0; 4 y 1 dan 2.5;
      4 y luego 2 dan 2.0 con un voto);
    - `ContratoOpenApiIT` (`crearComentario` y `valorarLibro`).
  - **Frontend:** 11 pruebas Vitest de `FormularioComentario`, `FormularioValoracion` y
    `ParticipacionLibro`, con 60 en total.
  - **Recorridos e2e:** «RULE-010 un visitante ve la invitación…» y «RULE-012 RULE-006 un cliente comenta
    y valora el libro», en los tres anchos con axe. Contra la pila: 81 pasan y 6 se omiten.
  - **Escenarios con `curl`:** en `docs/evidencias/002-pruebas.txt`.
- **Reglas P0 de 002:** las 6 tienen prueba (RULE-001, RULE-010, RULE-013, RULE-014, RULE-018 y
  RULE-026). La tabla completa está en `docs/trazabilidad.md`.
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
- **Interfaz** (`abcb5-ua`):
  - **Vitest:** `AnadirAlCarrito.test.tsx` (6 pruebas), `IndicadorCarrito.test.tsx` (5) y
    `carrito.test.ts` (8, una de ellas de T042).
  - **`e2e/carrito.spec.ts`**, contra la pila en 375, 768 y 1280 px con axe (SC-006):
    - «RULE-004 RULE-005 el carrito muestra líneas y total»;
    - «RULE-021 «+», «−», escribir y quitar»;
    - «RULE-021 axe con los controles…»;
    - «RULE-029 «Mi carrito» solo con líneas y con las unidades»;
    - «RULE-005 carrito vacío con total 0,00 €».
  - **T042** añade «RULE-019 añadir desde la ficha» en `ficha-libro.spec.ts` (#29).
  - En la CI de `main` (`9d78ac5`), `carrito.spec.ts` pasa contra la pila de compose.

### 5.4. 004 · Carrito persistente

- **Backend:** `./mvnw verify` con 17 pruebas unitarias y 138 de integración en verde. Las de 004 son:
  - `MigracionIdentidadIT` (6): esquema V30 y un carrito con un solo dueño;
  - `AutenticacionIT` (8): bcrypt, respuesta única, bloqueo y CSRF estable;
  - `PersistenciaVisitanteIT` (6): 30 días y caducidad;
  - `CombinacionCarritosIT` (8): suma, precio de la cuenta, 99, 50 y avisos;
  - `SesionCarritoIT` (9): cerrar sesión, inactividad y cambio de cuenta;
  - `ConcurrenciaSesionIT` (1): dos inicios de sesión a la vez no duplican líneas;
  - `ContratoSesionIT` (1).
- **Frontend:** 49 pruebas Vitest, incluidas `sesion.test.ts` y `FormularioSesion.test.tsx`.
- **Recorridos e2e:** `e2e/carrito-persistente.spec.ts`, en los tres anchos con axe, contra la pila con
  75 pasan y 6 se omiten. Los tres recorridos son:
  1. el carrito del visitante sigue ahí tras cerrar el navegador (RULE-022);
  2. iniciar sesión combina y vuelve a la página (RULE-019);
  3. cerrar sesión deja un visitante nuevo.
- **Reglas P0 de 004:** RULE-019 y RULE-022 tienen prueba. RULE-010 la cubren 003 y la historia 3 de
  002 (`docs/trazabilidad.md`).
- **Ejecución real:** `docs/evidencias/004-quickstart.txt` recorre la guía contra la pila desechable.
  Iniciar sesión y combinar tarda unos 0,13 s, y ninguna contraseña aparece en la salida. Hay además
  `004-pruebas.txt` y las 8 capturas de `004-capturas/`.
- **Comparación con el legacy:** en la revisión de §2.3 se comprobó en la aplicación en ejecución que
  el carrito vivía en la sesión HTTP y que sobrevivía al «Logout». 004 cambia las dos cosas, como
  cambios intencionados.

### 5.5. Verificación integrada (F6, `abcb5-ua`)

- **Recorrido cruzado** `e2e/recorrido-cruzado.spec.ts` (001 → 002 → 003 → 004), en los tres anchos con
  axe y con las cuentas `cliente7`–`cliente9`:
  1. buscar «Agile» y abrir su ficha (55,15 €);
  2. añadir 2 unidades como visitante;
  3. llegar al libro 2 por su categoría y añadir 1;
  4. carrito de 173,38 €;
  5. iniciar sesión: vuelve al carrito, que pasa a la cuenta;
  6. cerrar sesión: el navegador queda como un visitante vacío;
  7. volver a entrar: el carrito sigue ahí.

  Contra la pila de la rama de F6, 87 recorridos pasan y 6 se omiten (los que solo se ejecutan con el
  doble de la API).
- **Comparación con el legacy en ejecución** (`docs/evidencias/f6-comparacion/`, con
  `f6-comparar-legacy.py` y 8 capturas):
  - los libros 1, 2 y 11 coinciden en precio de lista, descuento, venta y ahorro;
  - en el carrito del libro 1 × 2, el libro 2 × 1 y el libro 11 × 2 coinciden el total (226,72) y dos
    líneas, y la del libro 11 da 110,31 en el legacy y 110,30 en la nueva (D06);
  - el propio legacy es incoherente: muestra 226,72 de total, pero sus líneas suman 226,73;
  - las otras diferencias visibles están explicadas una a una en el `README.md` de la carpeta.

  No se inició sesión en el legacy: su carrito se llena con la URL de `page4`, que no está protegida.
- **Máquina limpia** (`docs/evidencias/f6-maquina-limpia.txt`):
  - clon nuevo, `cp .env.example .env` y `docker compose up -d --build --wait`;
  - la pila queda sana sin pasos manuales;
  - 60 libros, 14 categorías, 69 autores y 9 cuentas de prueba;
  - Playwright desde el mismo clon: 83 pasan, 1 es inestable y 6 se omiten. La inestable encontró un defecto
    real (WCAG 2.4.2): la ficha se quedaba sin título un instante al volver del inicio de sesión (`router.push`)
    y al refrescarse tras comentar o valorar (`router.refresh`). Se corrigió en #35.
- **Vídeo de la comparación** (`F6-comparacion.mp4`, anexo C): los dos sistemas lado a lado con los mismos pasos.

## 6. Despliegue

`compose.yaml` levanta cuatro servicios en una red interna. Solo el proxy publica un puerto.

| Servicio | Imagen | Salud | Notas |
|---|---|---|---|
| `db` | `postgres:18.7-alpine3.25` | `pg_isready` | Volumen con nombre; nunca publica su puerto |
| `backend` | `backend/Dockerfile` (Temurin 25, sin root) | `GET /actuator/health` | Flyway crea el esquema y carga los datos al arrancar |
| `frontend` | `frontend/Dockerfile` (Next.js `standalone`, sin root) | `GET /salud` | Habla con el backend por la red interna |
| `proxy` | `nginxinc/nginx-unprivileged:1.30.6-alpine3.24` | `GET /salud-proxy` | `/api` va al backend y el resto al frontend; puerto `PUERTO_WEB` |

Cada servicio espera a que el anterior esté sano (`depends_on: condition: service_healthy`). Así,
`docker compose up -d --build --wait` solo termina cuando la aplicación responde.

- **Configuración:** solo por variables de entorno. Solo se versiona `.env.example`; `.env` está en
  `.gitignore` y la CI comprueba que no se sube ningún secreto.
  - `POSTGRES_*` y `PUERTO_WEB`;
  - `CARRITO_COOKIE_SEGURA` y `SESION_COOKIE_SEGURA`: `true` detrás de HTTPS;
  - `CUENTAS_PRUEBA` y `CUENTAS_PRUEBA_CONTRASENA` (D17).
- **Migración de datos:** con Flyway, en rangos por especificación.
  - **001 (V1–V9):** esquema del catálogo y V2, generado desde `data.sql` del legacy por
    `tools/generar-datos-catalogo.py`.
  - **002 (V10–V19):** valoraciones, autor del comentario y V11 (textos legibles).
  - **003 (V20–V29):** carrito.
  - **004 (V30–V39):** identidad y dueño del carrito.

  `MigracionCatalogoIT` comprueba en cada CI los recuentos: 60 libros, 14 categorías, 69 autores y 60
  reseñas.
- **Arranque en una máquina limpia:** clonar, `cp .env.example .env` y
  `docker compose up -d --build --wait`. Solo hace falta Docker con Compose; no hacen falta JDK ni
  Node.js. Se comprobó desde un clon nuevo (§5.5, `docs/evidencias/f6-maquina-limpia.txt`).
- **CI** (`.github/workflows/`), en cada PR:
  - la regla de oro (`legacy/` intacto, sin secretos, Spec Kit sin reinicializar);
  - el backend con Testcontainers;
  - el frontend: lint, tipos, Vitest y Playwright contra la pila de compose.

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
| 2026-12-10 | 002, historias 1 y 2, integrada → `002-implementada` (#18); 004 aclarada (`004-clarify`) |
| 2026-12-12 | 004 integrada → `004-implementada` (#30); historia 3 de 002 (#31) y «Añadir al carrito» en la ficha (T042 de 003, #29); memoria de `abcb5-ua` y página de la demo (#33) |
| 2026-12-14 | F6: máquina limpia repetida sobre `main` con las cuatro especificaciones, recorrido cruzado y comparación con el legacy, integrados (#32); la ficha conserva su título (#35) |
| 2026-12-14 | Cierre: trazabilidad hasta el commit y vídeo de comparación con el legacy (#36); el mensaje de una cantidad no válida dice qué corregir (RULE-009, #37); la prueba de RULE-029 deja de ser inestable (#39) |
| 15/01/2027 (aprox., confirmar en Moodle) | Entrega |

### 7.3. Esfuerzo real por integrante

**Datos objetivos de `main` a 2026-12-14** (`1aec42e`, sin commits de merge; la PR que
actualiza esta tabla no cuenta):

| | `aggg15` | `abcb5-ua` |
|---|---|---|
| Commits | 105 | 115 |
| Líneas escritas | 17.835 | 11.980 |
| Líneas generadas | 10.066 | 9.858 |
| PR integradas como autor | 13 | 14 |
| PR de otro revisadas | 14 | 13 |
| Horas | 15–20 h (estimadas) | 58 h (estimadas) |

Las líneas generadas son:
- la salida del plugin en `analysis/`;
- `package-lock.json`;
- `V2__catalogo_datos.sql`, que genera `tools/generar-datos-catalogo.py`;
- las evidencias.

Las líneas se cuentan con `git log --numstat`. Las PR y las revisiones salen de GitHub; cuentan también las que
se integraron en la rama de una especificación (#19, #21, #22 y #25).

Según el enunciado, la parte individual valora la autoría real: commits, especificaciones de las que
se es responsable y revisiones hechas al compañero.

## 8. Conclusiones

- **El plugin `code-modernization`** dio en poco tiempo un mapa útil del sistema y una lista de reglas
  con su cita en el código. Pero su salida es una hipótesis.
  - En la revisión de las P0 (§2.3) hubo que corregir RULE-019 y RULE-022. El plugin decía que ningún
    selector filtraba por `WROWNERID`, y sí lo hace.
  - La «Corrección 3» de RULE-025 confundía la categoría padre con la relacionada.
  - Sin ejecutar el legacy, esas reglas habrían llegado erróneas a las especificaciones.
- **Spec Kit** obligó a separar el qué del cómo y a dejar cada decisión escrita.
  - Las aclaraciones de clarify y las decisiones D06–D20 explican hoy por qué el carrito da 110,30 y no
    110,31.
  - `/speckit-analyze` encontró antes de implementar huecos reales: reglas sin citar en algunos FR, la
    prueba de SC-007 y la cuenta borrada.
  - El orden «prueba antes que implementación» se ve en el historial. La excepción es la base de 003 (esquema,
    entidades y cookie), que va antes que las pruebas de la API (§5).
- **Limitaciones:**
  - El ciclo completo pesa para cambios pequeños.
  - Las especificaciones apiladas (004 sobre 003, la historia 3 de 002 sobre 004) obligan a encadenar
    PR y a esperar revisiones.
  - Algunos problemas solo aparecen al ejecutar la pila completa: el token CSRF que rotaba con sesión,
    los «\n» de la semilla y el `role="status"` vacío. Las pruebas unitarias no los veían; los
    recorridos Playwright contra la pila, sí.
- **Uso responsable de la IA:**
  - El agente trabajó desde la cuenta de cada integrante, sin figurar como autor (`CLAUDE.md`, sin
    `Co-Authored-By`).
  - No tocó `legacy/` y no reprodujo credenciales del legacy: la comparación de F6 no inicia sesión
    en él.
  - No registró como ejecutada ninguna prueba que no lo estuviera: cada cifra de esta memoria sale de
    una ejecución guardada en `docs/evidencias/` o de la CI.
  - Las decisiones que tomó por encargo quedaron escritas como D16–D20 para que el compañero pudiera
    revisarlas.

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

#### Fase 1, 001 y 003 (`aggg15`)

**Fase 1** (el `map`, asignado a `abcb5-ua`, se ejecutó desde esta cuenta, como recoge el [agrupamiento](agrupamiento.md)): cada comando se ejecutó una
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

#### 002 y 004 (`abcb5-ua`)

El texto que recibió `/speckit-specify` queda en la cabecera de cada `spec.md`. `clarify`, `plan`,
`tasks`, `analyze` e `implement` se lanzaron sin argumentos; el contexto lo dan `CLAUDE.md`, la
constitución, `analysis/BookStore/*` y `docs/`. En clarify, `abcb5-ua` eligió las respuestas (en 004,
«1A, 2A, 3A»).

**`/speckit-specify` de 002:**

> Ficha de libro del catálogo público: datos del libro, autores, precio de lista, descuento, precio de
> venta y ahorro, valoración, reseñas editoriales y comentarios, a partir de las reglas extraídas del
> legacy (`analysis/BookStore/BUSINESS_RULES.md`) y de la revisión de las P0 (`docs/memoria.md` §2.3).

**`/speckit-specify` de 004:**

> Especificación 004 · Carrito persistente (issue #5, responsable abcb5-ua, revisa aggg15). Carrito
> guardado para usuarios y visitantes: identificador de visitante duradero, caducidad y combinación al
> iniciar sesión. Incluye la pieza mínima de identidad que necesita (iniciar y cerrar sesión),
> documentada como tal: no es un tercer módulo. Decisiones pendientes P02, P03 y P05; observaciones O06,
> O09, O10 y O11.

**Encargos de trabajo a Claude Code** desde la cuenta de `abcb5-ua` (resumidos):

- «implementa la 002»;
- «especifica la 004»;
- empezar 003 con `reparto.md` y `guia-interfaz.md`, y seguir con `tasks.md`;
- cerrar la parte propia de extremo a extremo: 004, historia 3 de 002, F6 y F7. Las condiciones del
  encargo fueron:
  - decidir en el orden «legacy comprobado > constitución > D01–D15 > 001/003» y registrar cada
    decisión como D16 en adelante;
  - pruebas P0 en commits `test(NNN)` antes de la implementación;
  - CSRF en las pruebas con la cookie y la cabecera, nunca `csrf()`;
  - no tocar `legacy/` ni la instancia de 8088 del compañero.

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

### C. Guion de la demo

Apoyo: `docs/demo/index.html`. Los vídeos van en `entrega/demo/videos/` y no se versionan. Se graban
contra la pila de compose, a 1280 px (el de la comparación, a 1920). Los 15 de la entrega los grabó `aggg15` el
2026-12-14 con guiones de Playwright que comprueban los valores que se ven; «Responsable» es quien responde de la
especificación. `003-HU2.mp4` y `F6-comparacion.mp4` se volvieron a grabar ese día con el mensaje de error de #37.

| Vídeo | Especificación · historia | Escenario (Dado / Cuando / Entonces) | Responsable |
|---|---|---|---|
| `001-HU1.mp4` | 001 · historia 1, recorrer por categorías | Dada la portada, cuando abro «Arts & Entertainment» y luego «Art», entonces veo los 18 libros de la categoría raíz y los 6 de «Art»; recargar muestra lo mismo y «Atrás» vuelve a la raíz | `aggg15` |
| `001-HU2.mp4` | 001 · historia 2, destacados | Dada la portada, entonces veo solo los 6 libros destacados del legacy, por título | `aggg15` |
| `001-HU3.mp4` | 001 · historia 3, categorías relacionadas | Dada «Art», entonces veo Architecture, Graphic Design e History; en «Arts & Entertainment», que no tiene relaciones, el bloque no aparece | `aggg15` |
| `001-HU4.mp4` | 001 · historia 4, buscar | Cuando busco «caravaggio», «0471» o «mcmorrough», entonces encuentro por título, ISBN y autor; «%» no actúa como comodín y, sin texto, salen los 60 libros de 10 en 10 | `aggg15` |
| `002-HU1.mp4` | 002 · historia 1, consultar la ficha | Dado el libro 2, cuando abro su ficha, entonces veo 63,08 €, el precio de lista tachado, 56,5 % y «Ahorras 81,92 €» sin desplazarme | `abcb5-ua` |
| `002-HU2.mp4` | 002 · historia 2, comentarios y reseñas | Dado el libro 2, cuando bajo en su ficha, entonces veo su comentario y su reseña editorial con fecha en español y saltos de línea en lugar de «\n»; ningún control permite editar la reseña | `abcb5-ua` |
| `002-HU3.mp4` | 002 · historia 3, comentar y valorar | Dado un visitante, entonces ve «Inicia sesión para comentar o valorar»; con `cliente4`, cuando publica «Muy útil» y valora con un 4, entonces el comentario aparece con la fecha de hoy y la media se actualiza | `abcb5-ua` |
| `003-HU1.mp4` | 003 · historia 1, añadir y ver importes | Cuando añado el libro 1 × 2 y el libro 2 × 1, entonces el total es 116,42 €; con el libro 11 × 2, su línea es 110,30 € y no los 110,31 € del legacy (D06) | `aggg15` |
| `003-HU2.mp4` | 003 · historia 2, cambiar cantidades y quitar | Dado el libro 1 × 3 y el libro 2 × 1, cuando uso «+», «−», escribo 5 y quito, entonces los importes los recalcula el servidor; 100 se rechaza con «Parámetros no válidos. Debe ser un número entero entre 1 y 99.» | `aggg15` |
| `003-HU3.mp4` | 003 · historia 3, saber si hay algo en el carrito | Dado un carrito con 3 unidades, entonces la cabecera muestra «Mi carrito (3)» en cualquier página; al vaciarlo, desaparece y el total es 0,00 € | `aggg15` |
| `004-HU1.mp4` | 004 · historia 1, el carrito del visitante se conserva | Dado un visitante con el libro 1 × 2, cuando cierra el navegador y vuelve, entonces el carrito sigue con 53,34 € | `abcb5-ua` |
| `004-HU2.mp4` | 004 · historia 2, combinar al iniciar sesión | Dado un visitante con el libro 1 × 2 y `cliente1` con el libro 1 × 1 en otro navegador, cuando inicia sesión, entonces vuelve a la página y el carrito tiene el libro 1 × 3 | `abcb5-ua` |
| `004-HU3.mp4` | 004 · historia 3, cerrar sesión | Dado `cliente1` con carrito, cuando cierra sesión, entonces el navegador queda sin carrito; al volver a entrar, el carrito sigue ahí | `abcb5-ua` |
| `F6-cruzado.mp4` | Recorrido cruzado | El de §5.5, de la búsqueda al carrito de la cuenta | `abcb5-ua` |
| `F6-comparacion.mp4` | Legacy y aplicación nueva, lado a lado | Dados los dos sistemas con los mismos pasos, entonces coinciden el precio del libro 2 (63,08 €) y el total (226,72 €); cambian la línea del libro 11 × 2 (110,31 y 110,30 €), la cantidad −3 (aceptada en el legacy; rechazada en la nueva con «Parámetros no válidos. Debe ser un número entero entre 1 y 99.») y el carrito al reabrir el navegador (perdido y conservado). Guion: `frontend/demo/comparacion.mjs` | `aggg15` |
