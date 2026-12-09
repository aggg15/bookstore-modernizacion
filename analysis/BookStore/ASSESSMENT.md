# Evaluación de BookStore

Generado con `/code-modernization:modernize-assess BookStore` el 2026-12-03 sobre `legacy/BookStore`
(copia real, no enlace; verificada con `bash tools/preparar-legacy.sh`: 1536 ficheros idénticos al
manifiesto). Análisis de solo lectura: no se escribió, compiló ni ejecutó nada dentro de `legacy/`.
Rutas relativas a `legacy/BookStore/`. **Es una hipótesis de trabajo**: cada regla P0 se comprobará
contra el código y la aplicación en ejecución durante la revisión de la fase 1.

## Resumen ejecutivo

BookStore es una tienda de libros web generada con **WebRatio 7.2.18** (`WEB-INF/descr/_model.descr`):
monolito Java con Struts 1.3.10, JSP, Hibernate 3.5.6 sobre Derby 10.5 (datos) y H2 en memoria
(carrito), desplegado en Tomcat 8.5 con JDK 8. Su tamaño propio es pequeño (≈22,8 KSLOC más 14.200
líneas de descriptores XML), pero el comportamiento está repartido entre 553 descriptores
declarativos, vistas SQL y 8 scripts Groovy, sin el modelo fuente de WebRatio. El riesgo es **alto**:
la pila completa está fuera de soporte, hay dos vías críticas de compromiso (Struts 1/BeanUtils y
cuentas demo con contraseñas en claro), los importes se calculan en coma flotante y los pedidos no
guardan el precio. Recomendación: **reconstruir (Rebuild)** por módulos sobre la arquitectura destino,
empezando por Catálogo y Carrito, tomando el legacy solo como evidencia del comportamiento.

## Inventario del sistema

Herramienta: `scc` (no hay `cloc`). Los `.descr` de WebRatio no los reconoce `scc`; se cuentan
aparte con `find` + `wc -l`.

| Ámbito | Ficheros | Líneas de código | Complejidad (`scc`) |
|---|---|---|---|
| Todo el árbol (`scc`) | 509 | 52.500 | 4.903 |
| Código propio (sin `WRResources/`, `Resources/`, `wrdefault/`, `builtin/`, `wr-js/`) | 132 | 22.780 | 1.747 |
| · JSP | 60 | 17.218 | 1.254 |
| · Java (entidades generadas + `docker/InitDatabase.java`) | 24 | 2.035 | 467 |
| · XML de configuración | 20 | 1.505 | — |
| · SQL (`structure.sql`, `data.sql`, `*_vdb.prepare.sql`) | 4 | 703 | — |
| · Groovy | 8 | 154 | 25 |
| Descriptores WebRatio `WEB-INF/descr/*.descr` | 553 | 14.224 (líneas) | no medida |
| Recursos de terceros: JS, CSS, HTML (CKEditor 4.3, jQuery 1.12.4, jQuery UI 1.9.2, flotr2…) | 377 | 29.720 | 3.156 |
| JAR en `WEB-INF/lib` (sin versión en el nombre, 47 MB) | 86 | — | — |

Ficheros propios más complejos (`scc --by-file -s complexity`): `page1_ajax.jsp` (75), `page1.jsp` (70),
`page43_ajax.jsp` (67), `page5_ajax.jsp` (62), `page21_ajax.jsp` (60), `page43.jsp` (56). Son JSP
generadas; `page21` («Book Details») concentra ficha, comentarios, reseñas, valoración y compra.

### Huella tecnológica

| Aspecto | Evidencia |
|---|---|
| Generador | WebRatio 7.2.18 (`WEB-INF/descr/_model.descr`); no está el modelo original ni Maven/Gradle (`docs/arquitectura.md`, apartado 10) |
| Web | Servlet 2.4 (`WEB-INF/web.xml`), Struts 1.3.10 con `WRActionServlet` y `SecurityFilter` de WebRatio; 16 acciones en `WEB-INF/conf/struts-config.xml` más las genéricas `page_*`, `form_*`, `operation_*` |
| Lógica | Unidades declarativas en `.descr` (cru/dlu/mfu = crear/borrar/modificar, seu = selector, enu = formulario, mathu = cálculo, hinu = índice jerárquico…), Groovy 1.5.6 en `WEB-INF/descr/groovy/` |
| Persistencia | Hibernate 3.5.6-Final; 12 `*.hbm.xml`; tres bases (`WEB-INF/classes/datamodel.xml:5-7`): `db5` Derby 10.5.3 en red (`jdbc:derby://localhost:50124/BookStoreDB`), `session_vdb` H2 1.3.174 en memoria por sesión (solo `Cart` y `CartItem`), `application_vdb` H2 vacía |
| Esquema | `WEB-INF/descr/sql/structure.sql`: 15 tablas y 9 vistas de cálculo (`BOOK_PRICE_VIEW`, `BOOK_SAVING_VIEW`, `ORDER_TOTAL_AMOUNT_VIEW`…); carrito en `WEB-INF/classes/session_vdb.prepare.sql` |
| Integraciones | Informes JasperReports 4.0.1 (`WEB-INF/descr/Cart*.jrxml`, servlet `wr-report`); tarea Quartz 2.1.6 `job2` «Init Database» (`WEB-INF/descr/_job.scheduler.xml`); conector FCKeditor publicado (`WEB-INF/web.xml:55-63`); servicio web declarado pero vacío (`_ws.descr:4`) |
| Ejecución | `Dockerfile:1` (`tomcat:8.5-jdk8-temurin`), `compose.yaml` (solo `127.0.0.1:8088`), `docker/start.sh`, `docker/InitDatabase.java` |
| Pruebas | **Ninguna**: no hay pruebas automáticas ni configuración de pruebas |

## Arquitectura de un vistazo

Dos *site views* (`_model.descr:9-17`): `sv1` «Public» y `sv3` «Administration» (protegida). 22 páginas
y 199 unidades. Diagrama de dominios en [`ARCHITECTURE.mmd`](ARCHITECTURE.mmd).

| # | Dominio | Piezas principales | Datos | ¿Se moderniza? |
|---|---|---|---|---|
| 1 | **Catálogo** (público) | page14 Inicio (`hinu1` categorías), page16 Categorías relacionadas, page21 Ficha, page66 Autor, page74 Comentario, page69 Reseñas (instancia pública `miu15`); valoración `miu18`→`opm1` con `groovy/setratings.groovy` | BOOK, CATEGORY, AUTHOR, BOOK_AUTHOR, COMMENT, EDITORIAL_REVIEW, CATEGORY_RELATED_CATEGORY y vistas de precio, ahorro, comentarios y reseñas | **Sí** (001, 002) |
| 2 | **Carrito** | page4 «Add To My Cart» (`enu2` → `miu17`→`opm14`: añadir), page2 «Cart» (`hym1`; `pwu10` líneas, `dau6` total; `miu12`→`opm13`: ±cantidad con `groovy/addORremovefromcart.groovy`) | CART, CART_ITEM y vistas de importes en H2 de sesión | **Sí** (003, 004) |
| 3 | Pedidos | Checkout `miu20`→`hym55` (crea ORDER y ORDER_ITEM y borra el carrito); gestión page42/page65 (`sv3/area2`) | ORDER, ORDER_ITEM y vistas de totales | No (límite con 004) |
| 4 | Identidad y acceso | Login `lgu3`, logout, registro page70 (`hym53`, `groovy/Over18user.groovy`), `_auth.descr`, `_access.descr` | USER, GROUP, MODULE, USER_GROUP, GROUP_MODULE | Solo la pieza mínima de 004 |
| 5 | Administración del catálogo | page1, page3, page5, page6, page9, page43, page58, page59, page60, page68/69 (`miu14`); búsquedas `pwu3`/`pwu15` | Escribe en las tablas de Catálogo | No |
| 6 | Informes | `hym54` «Export Cart As PDF» (page72) | **Lee ORDER y ORDER_ITEM, no CART** | No |
| 7 | Inicialización de datos | `job2` (`seu3` → `scu2`/`scu3` con `groovy/launchSQL.groovy`) y `docker/InitDatabase.java` | Todas las de `db5` | No (lo sustituye Flyway) |
| 8 | Plataforma | `index.jsp`, `_debug.jsp`, páginas de error, consola `/admin.do`, `RTXConfig.properties` | — | No |

Fronteras relevantes para el alcance:

- **Carrito → Pedidos**: el botón «Save Cart» de page2 (`miu20.descr:4`) es en realidad el checkout;
  el «Save Cart» de page4 (`miu17`) añade una línea. Dos nombres engañosos.
- **Catálogo → Carrito**: al añadir se copian título, precio de venta, miniatura y oid del libro de
  Derby a `CART_ITEM` (`oln103.descr:16-19`); `CART_ITEM.PRODUCT` es `varchar` sin clave foránea.
- **Catálogo ↔ Administración**: la instancia pública de reseñas (`miu15`) solo oculta en la vista
  editar y borrar (`page69.descr:73`), y `mfu7`/`dlu17` tienen `CheckPermission=false`.
- `BOOK_RELATED_BOOK` (111 filas en `data.sql`) no la lee ninguna pantalla.

## Perfil de ejecución en producción

**No hay telemetría disponible** (ni APM ni métricas). Los únicos registros son `WEB-INF/log/*.log`,
versionados con la entrega: `RTX.log:1` y `RTXError.log:1` contienen la misma traza
`SQLGrammarException` del selector `seu3` de `job2`, que es el mecanismo normal de «inicializar por
excepción» cuando aún no existen las tablas. La comparación de comportamiento se hará contra la
aplicación en ejecución (`http://localhost:8088`).

## Deuda técnica (10 principales)

| # | Deuda | Evidencia | Impacto en la modernización |
|---|---|---|---|
| 1 | Importes en `double` sin redondeo en ningún punto | `WEB-INF/descr/sql/structure.sql:39,43`; `WEB-INF/classes/session_vdb.prepare.sql:13`; `datamodel.xml` (`type="float"`) | Regla P0: `numeric`/`BigDecimal` con escala y redondeo explícitos (P04) |
| 2 | Fórmulas de precio y ahorro duplicadas (vista SQL y `mathu`); `mathu1` usa `Listprice - Price` pero declara `Price` y `Listing Price` | `structure.sql:218,224`; `WEB-INF/descr/mathu2.descr:4`; `WEB-INF/descr/mathu1.descr:4-6` | Una sola fuente de verdad en el dominio; comprobar en ejecución qué muestra el ahorro en administración |
| 3 | Carrito en H2 en memoria por sesión; el checkout escribe en Derby y borra en H2 sin transacción distribuida visible | `WEB-INF/classes/session_vdb.hibernate.cfg.xml:7-11`; `gtu1.descr`, `cru3.descr`, `dlu4.descr`, `dlu5.descr` | Cambio intencionado de 004: carrito persistente en PostgreSQL |
| 4 | `ORDER_ITEM` no guarda precio (el total se recalcula con el precio actual); `ORDER.STATUS` smallint mapeado como Boolean | `structure.sql:72-76,237-249`; `WEB-INF/classes/com/webratio/webapp/Order.hbm.xml:10` | Fuera de alcance (Pedidos), pero condiciona el límite de 004 (P02) |
| 5 | Contraseñas en claro (`<CryptAlgorithm/>` vacío) y credenciales de BD en el código | `WEB-INF/descr/_auth.descr:5`; `WEB-INF/classes/db5.hibernate.cfg.xml:10-12`; `docker/InitDatabase.java:12` | No migrar contraseñas (P05); secretos por entorno |
| 6 | Identificadores con `MaxPlusOneIncrementGenerator` (MAX+1) en los 10 mapeos persistentes; el carrito usa `IncrementGenerator` | `*.hbm.xml:7`; `cart/CartItem.hbm.xml:10` | Secuencias/identity de PostgreSQL y `setval` tras migrar |
| 7 | 17 JSP `_ajax` que duplican ≈75 % de su página; tres pares de JSP idénticas | `page1_ajax.jsp` frente a `page1.jsp`; `page58_miu3.jsp` = `page58_miu4.jsp` | No se portan: una vista por pantalla y API REST |
| 8 | Pila sin soporte y JAR sin gestor de dependencias | `Dockerfile:1`; `WEB-INF/lib/*.jar` (Struts 1.3.10, Hibernate 3.5.6, Groovy 1.5.6, log4j 1.2.16…) | Reconstrucción, no actualización |
| 9 | Superficie de depuración y fugas: `_debug.jsp`, trazas en las páginas de error, `developmentMode` activo por defecto, `/luceneIndexer` sin uso | `_debug.jsp:5,26,38,43`; `WebRatio_Default.error.jsp:79-83`; `WEB-INF/conf/RTXConfig.properties:54-56`; `struts-config.xml:277` | `ProblemDetail` sin trazas en el destino |
| 10 | Groovy muerto o defectuoso: 3 scripts sin referencias; valoración `(rating + avgbefore)/2` (no es la media y trunca); mayoría de edad `365*18` días; inicialización de BD duplicada | `groovy/setratings.groovy:7`; `groovy/Over18user.groovy:17,24`; `groovy/launchSQL.groovy:12`; `docker/InitDatabase.java:28-48` | Revisar en extract-rules si la valoración entra en 002; Flyway sustituye la inicialización |

Otras anomalías: el forward global apunta a `/pageUnknown.jsp`, que no existe
(`WEB-INF/conf/struts-config.xml:248`); `application_vdb` está declarada y vacía; `BOOK.AUTHORS_LIST`
desnormaliza `BOOK_AUTHOR` (`structure.sql:47`).

## Hallazgos de seguridad

Inventario de credenciales en `SECRETS.local.md` (ignorado por Git; no se comparte). 25 hallazgos:
2 críticos, 5 altos, 9 medios y 9 bajos. Los CVE citados son de conocimiento del auditor, no de una
herramienta SCA: confirmarlos con OWASP Dependency-Check. Los marcados «por verificar» requieren la
aplicación en ejecución.

| ID | CWE | Severidad | Ubicación | Hallazgo |
|---|---|---|---|---|
| SEC-001 | CWE-470, CWE-915 | Crítica | `WEB-INF/conf/struts-config.xml:279-280`; `struts-core.jar` 1.3.10, `commons-beanutils-core.jar` 1.8.3 | Manipulación de `class.classLoader` por parámetros (CVE-2014-0114) en `/loginAction.do` y `/admin.do`, sin autenticar; con Tomcat 8.5 puede acabar en ejecución remota |
| SEC-002 | CWE-798, CWE-1392 | Crítica | `WEB-INF/descr/sql/data.sql:26-27` | Cuentas demo de cliente y administrador con contraseñas triviales, publicadas en el README del legacy |
| SEC-003 | CWE-434, CWE-306 | Alta (por verificar) | `WEB-INF/web.xml:55-63`; `fckeditor.jar` 2.3 | Conector FCKeditor que permite listar y subir ficheros sin autenticación; ninguna página usa CKEditor |
| SEC-004 | CWE-434 | Alta | `WEB-INF/descr/enu3.descr:24,36`; `WEB-INF/conf/RTXConfig.properties:21-26` | Portadas subidas sin validar tipo, con su nombre original, dentro del webroot (`upload/`) |
| SEC-005 | CWE-256, CWE-916 | Alta | `WEB-INF/descr/_auth.descr:5`; `structure.sql:22` | Contraseñas almacenadas en claro |
| SEC-006 | CWE-798, CWE-200, CWE-352 | Alta | `_model.descr:7`; `WEB-INF/administration/PropertiesSection.jsp:80-90` | Consola `/admin.do` accesible con credencial fija: propiedades del sistema, logs y módulos |
| SEC-007 | CWE-639, CWE-862 | Alta si se confirma | `mfu18.descr:17`, `dlu14`, `dlu17`, `page65.descr:7` | Unidades de módulos con `CheckPermission=false`; el permiso solo se comprueba en el `miu` externo |
| SEC-008 | CWE-798, CWE-261 | Media | `db5.hibernate.cfg.xml:10-12`; `docker/InitDatabase.java:12` | Credencial de Derby en el código; el «cifrado» es Base64 |
| SEC-009 | CWE-321 | Media | `_model.descr:53` | Clave fija de la cookie `USER_CREDENTIALS` (uso no confirmado) |
| SEC-010 | CWE-20, CWE-1284 | Media | `WEB-INF/descr/enu2.descr:12,19`; `enu3.descr` | Cantidad del carrito solo obligatoria (admite negativos); descuento sin rango (precio negativo si > 100) |
| SEC-011 | CWE-319, CWE-614 | Media | `lgu3.descr:10`; `compose.yaml:4-5` | Sin TLS ni cookie `Secure` |
| SEC-012 | CWE-307 | Media | `struts-config.xml:279`; `_auth.descr:6` | Login sin límite de intentos |
| SEC-013 | CWE-521 | Media | `WEB-INF/descr/enu20.descr:13,72-100` | Registro sin política de contraseñas |
| SEC-014 | CWE-694 | Media (por verificar) | `User.hbm.xml:9` (`unique="false"`); `structure.sql:21` | Nombre de usuario no único |
| SEC-015 | CWE-209, CWE-489 | Media | `WebRatio_Default.error.jsp:79-83`; `RTXConfig.properties:54-56` | Trazas en la página de error y modo desarrollo activo |
| SEC-016 | CWE-1104, CWE-1395 | Media | `WEB-INF/lib/*`, `WRResources/*` | Dependencias con CVE públicos (commons-fileupload 1.3.3, jackson-databind 2.4.1, log4j 1.2.16, xalan 2.7.2, h2 1.3.174, jQuery 1.12.4, CKEditor 4.3…) |
| SEC-017 | CWE-250, CWE-1104 | Media | `Dockerfile:1-8` | Imagen sin soporte, sin `USER` ni digest |
| SEC-018 | CWE-489, CWE-79 | Baja | `_debug.jsp:5,23,26,38` | Refleja `op` sin escapar y puede abrir un puerto de depuración (requiere flag de arranque ausente) |
| SEC-019 | CWE-352 | Baja | `WebRatio_Default.login.jsp:24`; `WEB-INF/administration/WRAdminLogin.jsp:21` | Formularios de login sin token CSRF (mitigado por comprobación de Origin) |
| SEC-020 | CWE-155 | Baja | `pwu3.descr:9-11,19`; `pwu15.descr:20` | Búsqueda parametrizada pero sin escapar `%` y `_` |
| SEC-021 | CWE-22, CWE-89 (latente) | Baja | `groovy/launchSQL.groovy:10,18` | Ejecuta SQL de un fichero cuya ruta se concatena (hoy constante) |
| SEC-022 | CWE-532 | Baja | `groovy/computeover18.groovy:16-25`; `groovy/manageauthors.groovy:22` | Datos personales en stdout |
| SEC-023 | CWE-538, CWE-200 | Baja | `WEB-INF/log/*.log`; `db5.hibernate.cfg.xml:33` | Logs y ruta personal del desarrollador dentro de la entrega |
| SEC-024 | CWE-1339, CWE-681 | Baja (integridad) | `structure.sql:39,43`; `cru7.descr:9` | Importes en coma flotante |
| SEC-025 | CWE-799, CWE-306 | Baja | `enu12.descr:13-14`; `page74.descr:7`; `docker/start.sh:5` | Valoraciones y comentarios sin límite; Derby sin autenticación; sin CSP ni `X-Frame-Options` |

Comprobado y **no vulnerable**: HQL parametrizado; `CSRFToken` en los 20 formularios de página;
comentarios escapados con `<c:out>` (`page21.jsp:649`); el precio del carrito sale de la base de datos,
no del cliente (`oln103.descr:16-19`); el registro fija el grupo Customers en el servidor
(`ln125.descr:16-17`).

Para Catálogo y Carrito, las reglas del destino deben cubrir SEC-010 (cantidad > 0, descuento 0–100),
SEC-024 (`numeric`), SEC-020 (comodines), SEC-007 (autorización por endpoint y propiedad del carrito) y,
en la pieza mínima de identidad de 004, SEC-005 y SEC-013 (hash y política de contraseñas) sin migrar
ninguna cuenta ni contraseña (SEC-002).

## Lagunas de documentación (5 principales)

`README.md` y `docs/arquitectura.md` explican la pila y el despliegue, pero no el comportamiento:

1. **Qué hace cada unidad WebRatio.** Sin el modelo fuente, el comportamiento está en 553 `.descr` con
   identificadores opacos (`cru7`, `oln103`, `miu20`…) y nombres engañosos («Save Cart» añade una línea
   en `miu17` y crea el pedido en `miu20`).
2. **El ciclo de vida del carrito.** No se documenta que vive en H2 por sesión, que guarda el precio al
   añadir (`UNITARY_AMOUNT`), que añadir dos veces el mismo libro crea otra línea, ni que +/− a 0 borra
   la línea (`groovy/addORremovefromcart.groovy`).
3. **Cómo se calculan los importes.** Precio = lista − lista × descuento / 100 y ahorro en vistas SQL
   (`structure.sql:216-226`) y duplicados en `mathu1`/`mathu2`; los pedidos recalculan con el precio
   actual. Nada indica moneda, precisión ni redondeo.
4. **Quién puede hacer qué.** La visibilidad de «Buy» y «Comment» depende de `UserCtxParam` comparado con
   números fijos (`page21.descr:167`, `page69.descr:73`), y varias unidades no comprueban permisos.
5. **Qué imprime el informe PDF y cómo se inicializa la base.** `docs/arquitectura.md:17` dice «el
   carrito en PDF», pero `hym54` imprime un pedido; la base se crea «por excepción» desde `job2` y otra
   vez desde `docker/InitDatabase.java`.

## Escala relativa

| Medida | KSLOC | Índice (2,94 × KSLOC^1,10) |
|---|---|---|
| Código propio contado por `scc` | 22,8 | 91,5 |
| Código propio + descriptores `.descr` | 37,0 | 156,1 |
| Árbol completo (incluye JS/CSS de terceros) | 52,5 | 229,4 |

El índice es **solo una medida relativa de tamaño para comparar sistemas**. No es un plazo ni un
coste: supone productividad de un equipo humano y no aplica a una modernización asistida. Se ignoran
las líneas de coste y calendario que imprime `scc`.

## Patrón de modernización recomendado

**Rebuild (reconstrucción)**. No es viable una actualización de la misma pila (`uplift`): falta el
modelo WebRatio del que se genera el código, el runtime de WebRatio 7.2 y Struts 1 no tienen sucesor
compatible, y la lógica vive en descriptores declarativos, vistas SQL y Groovy en lugar de en código
que se pueda migrar. Tampoco basta reorganizar (Refactor/Rearchitect) sobre la misma base, porque
las dependencias críticas (SEC-001, SEC-016, SEC-017) no se pueden actualizar sin reescribir. Lo que
sí se conserva es la intención: reglas de precio, carrito y catálogo, esquema y datos iniciales. Por
eso se reconstruye sobre la arquitectura destino de `docs/arquitectura-destino.md` (monolito modular
Spring Boot + Next.js + PostgreSQL), módulo a módulo y empezando por Catálogo y Carrito, con el legacy
como evidencia del comportamiento y fuente de las migraciones Flyway.

En el plugin, este patrón corresponde a `/code-modernization:modernize-reimagine`. **En este proyecto
la construcción no se hace con el plugin** sino con GitHub Spec Kit (especificaciones 001–004), según
`CLAUDE.md`; del plugin solo se usan `assess`, `map` y `extract-rules`.

### Versiones de destino

Fijadas por el enunciado y `CLAUDE.md` (elección de las personas: se comprueban, no se sustituyen).

| Componente | Versión | Fin de soporte | Comprobado (fuente, fecha) | Estado |
|---|---|---|---|---|
| Java (Eclipse Temurin) | 25 LTS (25.0.5) | 2033-09-30 | endoflife.date/api/v1/products/eclipse-temurin, 2026-12-03 | supported |
| Spring Boot | 4.x: usar **4.2** (4.2.0) | 4.2: 2027-12-31 · 4.0: 2026-12-31 | endoflife.date/api/v1/products/spring-boot, 2026-12-03 | supported (4.2); 4.0 **ends soon** |
| PostgreSQL | 18 (18.7) | 2030-11-14 | endoflife.date/api/v1/products/postgresql, 2026-12-03 | supported (existe 19) |
| Next.js | 16 (16.4.6) | soporte activo hasta 2026-10-22; seguridad hasta 2027-10-22 | endoflife.date/api/v1/products/nextjs, 2026-12-03 | supported (solo parches de seguridad) |
| Node.js | `CONTRIBUTING.md` pide 22 | 22: 2027-04-30 · 24 LTS: 2028-04-30 · 26 LTS: 2029-04-30 | endoflife.date/api/v1/products/nodejs, 2026-12-03 | 22 **ends soon**: proponer 24 o 26 LTS |

Decisiones para las personas (P07, en el plan de 001): Spring Boot 4.0 deja de tener soporte el
2026-12-31, antes de la entrega; conviene fijar 4.2. Node.js 22 acaba el 2027-04-30; conviene 24 o 26 LTS.
