# BookStore modernizado · Práctica SDD Parte II

Modernización de la tienda de libros BookStore, del legacy WebRatio (Struts 1, JSP, Hibernate sobre
Derby y H2) a **Java 25 + Spring Boot 4**, **Next.js + TypeScript** y **PostgreSQL 18**. Primero se
hace ingeniería inversa con el plugin `code-modernization` y después se reconstruye con GitHub
Spec Kit.

Módulos modernizados: **Catálogo** y **Carrito**. Integrantes y reparto:
[agrupamiento](docs/agrupamiento.md).

## Estado

| Hito | Estado |
|---|---|
| Fase 1: assess, map y extract-rules | Hecha → `v0-analisis` |
| Constitución (`.specify/memory/constitution.md`) | 1.0.0, ratificada el 2026-12-10 |
| 001 · Catálogo: navegación, categorías y búsqueda | Implementada → `001-implementada` |
| 002 · Catálogo: ficha de libro | En revisión (#18) |
| 003 · Carrito: artículos e importes | Implementada → `003-implementada` |
| 004 · Carrito persistente e identidad mínima | En curso |
| F6 · Despliegue y verificación integrada · F7 · Entrega | En curso (#10, #11) |

## Estructura

```text
├── legacy/BookStore/      copia de solo lectura del legacy (no se versiona: tools/preparar-legacy.sh)
├── analysis/BookStore/    salida del plugin code-modernization
├── .specify/              Spec Kit (constitución en .specify/memory/constitution.md)
├── specs/NNN-…/           una carpeta por especificación
├── backend/               Spring Boot 4 (Java 25)
├── frontend/              Next.js + TypeScript
├── proxy/                 configuración de nginx (proxy de entrada)
├── docs/                  memoria, agrupamiento, trazabilidad, decisiones y enunciado
├── tools/                 utilidades del grupo
└── .claude/               settings.json (protección del legacy y plugin) y skills de Spec Kit
```

## Preparación

Ver [CONTRIBUTING](CONTRIBUTING.md): clonar, copiar y verificar el legacy, abrir Claude Code e
instalar el plugin.

Para ejecutar el legacy como referencia (`http://localhost:8088`, con las cuentas de demostración que
indica su propio README; no se reproducen aquí), desde una copia aparte del original de Moodle, para
no escribir en `legacy/`:

```sh
cd /ruta/a/BookStoreNuevoOpencode && docker compose up -d --build
```

## Arranque de la aplicación modernizada

Requisitos: Docker con Compose. No hace falta JDK ni Node.js para arrancarla.

```sh
cp .env.example .env              # y poner una contraseña propia en POSTGRES_PASSWORD
docker compose up -d --build --wait
```

La aplicación queda en <http://localhost:8000>. `compose.yaml` levanta cuatro servicios:
- PostgreSQL 18.7 con volumen;
- el backend: Flyway crea el esquema y carga los datos del legacy (60 libros, 14 categorías, 69 autores);
- el frontend;
- un proxy nginx sin root: `/api` va al backend y el resto al frontend.

Solo el proxy publica un puerto. `--wait` espera a que las comprobaciones de salud de todos pasen.

Para pararla: `docker compose down`. Con `down -v` se borra también la base de datos, y en el
siguiente arranque Flyway la vuelve a crear desde cero.

### Variables de entorno

Solo se versiona `.env.example`. `.env` no se sube.

| Variable | Para qué | Valor de ejemplo |
|---|---|---|
| `POSTGRES_DB`, `POSTGRES_USER` | Base de datos y usuario del backend | `bookstore` |
| `POSTGRES_PASSWORD` | Contraseña de la base de datos | La tuya; no dejes la de ejemplo |
| `PUERTO_WEB` | Puerto del proxy en la máquina | `8000` |
| `CARRITO_COOKIE_SEGURA` | Cookie `CARRITO` solo por HTTPS | `false` en `http://localhost`; `true` detrás de HTTPS |

### Qué se puede hacer

| Página | Especificación |
|---|---|
| `/`: libros destacados y categorías | 001 |
| `/categorias/{id}`: libros de una categoría, paginados, y categorías relacionadas | 001 |
| `/buscar?q=…`: búsqueda por título, autor o ISBN | 001 |
| `/libros/{id}`: ficha del libro con precios, comentarios y reseñas | 002 (#18) |
| `/carrito`: añadir, «+», «−», cambiar la cantidad y quitar, con importes calculados en el servidor; «Mi carrito (N)» en la cabecera | 003 |

La API REST está en `/api/catalogo/…` y `/api/carrito/…`, y su contrato en `specs/NNN-…/contracts/*.openapi.yaml`.
Las escrituras necesitan el token CSRF: la cookie `XSRF-TOKEN` y la cabecera `X-XSRF-TOKEN` con el mismo valor.

**Usuarios de prueba:** todavía no hay inicio de sesión; lo trae 004. El carrito de 003 es el del
visitante y va en una cookie. Las cuentas de demostración del legacy no se usan en la aplicación nueva.

## Pruebas

| Qué | Cómo | Necesita |
|---|---|---|
| Backend: unitarias e integración (Testcontainers con PostgreSQL 18) | `cd backend && ./mvnw verify` | JDK 25 y Docker |
| Frontend: unitarias, lint y tipos | `cd frontend && npm ci && npm test && npm run lint && npm run typecheck` | Node.js 24 |
| Recorridos Playwright contra un doble de la API (Catálogo; el carrito se omite) | `cd frontend && npx playwright install chromium && npm run e2e` | Node.js 24 |
| Recorridos Playwright contra la pila completa (Catálogo y Carrito) | Con la pila arrancada, `cd frontend && E2E_BASE_URL=http://localhost:8000 npm run e2e` | Pila de compose |

Los recorridos se hacen en 375, 768 y 1280 px, con axe. Cada prueba de una regla P0 lleva su
`RULE-xxx` en el nombre ([trazabilidad](docs/trazabilidad.md)). La CI (`.github/workflows/`) ejecuta
la regla de oro, el backend y el frontend en cada PR. `main` solo acepta cambios por PR, con una
aprobación y las tres comprobaciones en verde.

**Validación contra la pila y comparación con el legacy:**
- 001, con el legacy en `http://localhost:8088`: `python3 -I docs/evidencias/001-comparar-legacy.py`. Compara los destacados, «Art» y las categorías relacionadas.
- 003: `bash tools/quickstart-003.sh <fichero .env>`. Recorre la guía de `specs/003-carrito-articulos/quickstart.md` contra una pila desechable (`-p bs-t036`, `PUERTO_WEB=18010`; ver la cabecera del script).

Las salidas guardadas están en `docs/evidencias/`.

## Documentación

[Plan de trabajo (PDF)](docs/plan-de-trabajo.pdf) · [Memoria](docs/memoria.md) · [Trazabilidad](docs/trazabilidad.md) · [Decisiones](docs/decisiones.md)
· [Instrucciones para el agente](CLAUDE.md) · [Enunciado](docs/Practica-SDD-II-Modernizacion-BookStore.pdf)
