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
| `/code-modernization:modernize-map BookStore` | `abcb5-ua` (lo ejecutó `aggg15`, ver #1) |
| `/code-modernization:modernize-extract-rules BookStore "<patrón>"` | Se lanza una sola vez, juntos, con el patrón de Catálogo + Carrito |
| Revisión humana de las reglas P0 | Cada persona, las reglas de sus dos especificaciones |
| Constitución (`/speckit-constitution`) | Redacta `aggg15`, revisa `abcb5-ua` en PR |
| `docs/memoria.md` | Cada uno los apartados de sus especificaciones; el resto, a medias (ver la propuesta de reequilibrio) |

**Estado: acordado el 2026-12-03.** `aggg15` comunica la aceptación del reparto por parte del grupo;
`abcb5-ua` lo ratifica al aprobar la PR que introduce este cambio.

## Propuesta de reequilibrio del trabajo (2026-12-10)

**Estado: acordada el 2026-12-10.** La propuso `aggg15` y la aprobó `abcb5-ua` en la PR #17, con
los comentarios de su revisión. Sustituye al reparto anterior en lo que cambia.

**Motivo.** Antes de F3, el trabajo hecho en el repositorio está muy descompensado. A 2026-12-10, en
las ramas remotas y sin contar merges:

| Integrante | Commits | Líneas añadidas | PR abiertas |
|---|---|---|---|
| `aggg15` | 16 | 17.932 (unas 9.400 de análisis y evidencias generados) | 6 |
| `abcb5-ua` | 2 | 54 | 0 |

El reparto de especificaciones (dos por persona) es equilibrado. La diferencia viene de tres cosas:

- Casi todo el trabajo común lo ha hecho `aggg15`: preparación del repositorio, CI, análisis,
  revisión de las P0 de 001 y 003 y constitución. También ejecutó el `map`, asignado a `abcb5-ua`.
- El esqueleto común (backend, frontend, compose y migración), que es el bloque de código más
  grande, está asignado entero a 001.
- 002 y 004 aún no han podido empezar.

`abcb5-ua` también desarrolla, no solo revisa. Para equilibrar el código y las tareas comunes que
quedan, se propone lo siguiente.

### 1. El esqueleto común de 001 se divide

001 sigue siendo de `aggg15`, pero las tareas de su `tasks.md` se marcan con su responsable:

| Parte del esqueleto | Responsable | Revisor |
|---|---|---|
| Backend base: monolito modular, límites por módulo, Spring Security, OpenAPI y tratamiento de errores | `aggg15` | `abcb5-ua` |
| Migraciones Flyway del catálogo (V1–V9): esquema, datos del legacy y normalización de ISBN | `aggg15` | `abcb5-ua` |
| Frontend base: aplicación Next.js + TypeScript + Tailwind, maquetación y navegación comunes, cliente de la API, estados de carga, error y vacío, y base accesible (WCAG 2.2 AA, axe, 375/768/1280 px) | `abcb5-ua` | `aggg15` |
| `compose.yaml` (proxy, frontend, backend y PostgreSQL 18 con volumen y comprobaciones de salud), `.env.example` y su paso en el CI | `abcb5-ua` | `aggg15` |
| Configuración de Playwright y el primer recorrido de Catálogo | `abcb5-ua` | `aggg15` |
| Funcionalidad de 001 en el backend: API de portada, categorías, relacionadas y búsqueda | `aggg15` | `abcb5-ua` |
| Pantallas de 001 (portada, categoría y búsqueda) contra el contrato. Cambio del 2026-12-10: lo propuso `abcb5-ua` en #17 y lo aceptó `aggg15` | `abcb5-ua` | `aggg15` |

Para que cada parte la revise la otra persona:

- `abcb5-ua` trabaja en una rama `001-base-frontend`, que sale de `001-catalogo-navegacion` y vuelve a
  ella mediante una PR revisada por `aggg15`.
- La PR final de 001 hacia `main` la revisa `abcb5-ua`, como estaba previsto, y cubre lo que hizo
  `aggg15`.
- Es la única excepción a «una rama por especificación», y queda anotada aquí.

### 2. F6 (despliegue y verificación integrada, #10) pasa a liderarla `abcb5-ua`

- **`abcb5-ua`:**
  - `compose.yaml` definitivo y `README.md` (arranque, usuarios de prueba y pruebas);
  - prueba en máquina limpia;
  - comparación con el legacy (3 libros y el flujo del carrito).
- **`aggg15`:**
  - comprobar los recuentos de la migración (60 libros, 14 categorías, 69 autores);
  - revisar lo anterior.
- **Ambos:** los recorridos Playwright en CI y el recorrido cruzado 001 → 002 → 003 → 004.

### 3. Memoria y entrega (F7, #11)

- Cada uno redacta los apartados de sus especificaciones.
- `aggg15` ya ha redactado los de análisis, revisión de las P0 y constitución. Los apartados comunes
  que faltan los redacta `abcb5-ua` y los revisa `aggg15`: despliegue, verificación integrada,
  conclusiones y guion de la demo.
- La página HTML de la demo y la comprobación de los zip siguen siendo de `abcb5-ua`, y el
  empaquetado, de `aggg15`.

### 4. Cada uno hace su parte desde su cuenta

- Cada integrante hace sus tareas desde su propia cuenta y con su propio entorno.
- Ninguno ejecuta ni sube trabajo asignado al otro, tampoco a través de su agente de IA.
- No se atribuyen commits a quien no ha hecho el trabajo.
- Si alguien se bloquea, lo dice en su issue y se reasigna por escrito.

## Seguimiento en GitHub

Un hito por fase del [plan de trabajo](plan-de-trabajo.pdf) y una issue por fase o especificación,
asignada a su responsable:

| Fase | Issue | Responsable |
|---|---|---|
| F0 · Preparación del equipo | #8 | ambos |
| F1 · Análisis del legacy | #1 (PR #7) | ambos (assess `aggg15`, map `abcb5-ua`) |
| F2 · Constitución | #9 | `aggg15` (revisa `abcb5-ua`) |
| F3–F5 · 001 | #2 | `aggg15` |
| F3–F5 · 002 | #3 | `abcb5-ua` |
| F3–F5 · 003 | #4 | `aggg15` |
| F3–F5 · 004 | #5 | `abcb5-ua` |
| F6 · Despliegue y verificación integrada | #10 | ambos |
| F7 · Memoria, demo y entrega | #11 | ambos |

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
