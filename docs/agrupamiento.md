# Agrupamiento y reparto

Fecha: 2026-11-25. Grupo de dos integrantes. Módulos: **Catálogo** (obligatorio) y **Carrito** (segundo
módulo, justificado en [decisiones](decisiones.md#d02)).

| Integrante | Usuario GitHub | Nombre académico |
|---|---|---|
| 1 | `aggg15` (propietario del repositorio) | _pendiente de completar_ |
| 2 | `abcb5-ua` | _pendiente de completar_ |

Claude Code no es integrante del grupo. Los nombres académicos no se deducen de los usuarios de GitHub.

## Especificaciones (reparto mixto: dos por persona)

Cada especificación tiene su issue, su rama `NNN-nombre` (la crea Spec Kit) y su PR hacia `main`, que
revisa y aprueba la otra persona con comentarios por escrito.

| Especificación | Módulo | Contenido | Responsable | Revisor |
|---|---|---|---|---|
| `001-catalogo-navegacion` | Catálogo | Inicio, libros destacados, categorías con jerarquía padre/hija y relacionadas, listado por categoría y búsqueda. Incluye el esqueleto común (backend, frontend, compose, migración Flyway del catálogo). | `aggg15` | `abcb5-ua` |
| `002-catalogo-ficha-libro` | Catálogo | Ficha de libro: autores, precio, ahorro, reseñas editoriales y comentarios. | `abcb5-ua` | `aggg15` |
| `003-carrito-articulos` | Carrito | Añadir, modificar y quitar artículos; importes parciales y total en el servidor con BigDecimal. | `aggg15` | `abcb5-ua` |
| `004-carrito-persistente` | Carrito | Carrito persistente en PostgreSQL para usuarios y visitantes: identificador de visitante, expiración y combinación al iniciar sesión. Incluye la pieza mínima de identidad que necesita (se documenta como tal, no es un tercer módulo). | `abcb5-ua` | `aggg15` |

Los nombres de las carpetas son orientativos: los fija `/speckit-specify` al crear cada especificación.

## Fase 1 (descubrimiento) y piezas comunes

| Tarea | Propuesta |
|---|---|
| `/code-modernization:modernize-assess BookStore` | `aggg15` |
| `/code-modernization:modernize-map BookStore` | `abcb5-ua` |
| `/code-modernization:modernize-extract-rules BookStore "<patrón>"` | Se lanza una sola vez, juntos, con el patrón de Catálogo + Carrito |
| Revisión humana de las reglas P0 | Cada persona, las reglas de sus dos especificaciones |
| Constitución (`/speckit-constitution`) | Redacta `aggg15`, revisa `abcb5-ua` en PR |
| `docs/memoria.md` | Cada uno los apartados de sus especificaciones; el resto, a medias |

**Estado: propuesta pendiente de confirmar por ambos integrantes.** Hasta que conste el acuerdo aquí
(con fecha), no se da por aceptada.

## Orden y dependencias

1. Fase 1 completa, revisada y etiquetada `v0-analisis`.
2. Constitución en `main`.
3. `001` y `002` pueden especificarse y aclararse en paralelo; `001` implementa primero el esqueleto
   común y la migración del catálogo, de la que dependen `002`, `003` y `004`.
4. `003` antes que `004` (la persistencia se apoya en las operaciones del carrito).

## Autoría registrada

Se completa con lo que conste en GitHub (autor de commits y PR, aprobación del revisor).

| Especificación | PR | Autoría observada | Revisión registrada | Situación |
|---|---|---|---|---|
| 001 | — | — | — | Sin empezar |
| 002 | — | — | — | Sin empezar |
| 003 | — | — | — | Sin empezar |
| 004 | — | — | — | Sin empezar |
