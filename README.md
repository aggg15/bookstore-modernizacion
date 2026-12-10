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
| Estructura del repositorio y Spec Kit 1.0.11 (Claude Code) | Hecho (2026-11-25) |
| Fase 1: assess, map, extract-rules → `v0-analisis` | En curso: assess hecho (2026-12-03) |
| Constitución | Pendiente |
| 001 · 002 · 003 · 004 | Pendientes |

## Estructura

```text
├── legacy/BookStore/      copia de solo lectura del legacy (no se versiona: tools/preparar-legacy.sh)
├── analysis/BookStore/    salida del plugin code-modernization
├── .specify/              Spec Kit (constitución en .specify/memory/constitution.md)
├── specs/NNN-…/           una carpeta por especificación
├── backend/               Spring Boot 4 (Java 25)
├── frontend/              Next.js + TypeScript
├── docker/                Dockerfiles y configuración del proxy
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

En una máquina limpia, con Docker:

```sh
cp .env.example .env              # y poner una contraseña propia en POSTGRES_PASSWORD
docker compose up -d --build --wait
```

La aplicación queda en <http://localhost:8000> (`PUERTO_WEB` lo cambia). `compose.yaml` levanta PostgreSQL
18.7 con volumen, el backend (Flyway crea el esquema y carga los datos del legacy), el frontend y un
proxy nginx sin root (`/api` → backend, el resto → frontend). Solo el proxy publica un puerto.

Pruebas:

- Backend: `cd backend && ./mvnw verify` (Testcontainers con PostgreSQL).
- Frontend: `cd frontend && npm test` y `npm run e2e` (Playwright con axe en 375/768/1280 px, contra
  un doble de la API). Con la pila arrancada, `E2E_BASE_URL=http://localhost:8000 npm run e2e`.
- Comparación con el legacy en `http://localhost:8088`: `python3 -I docs/evidencias/001-comparar-legacy.py`.

Usuarios de prueba: _pendiente (004)_.

## Documentación

[Plan de trabajo (PDF)](docs/plan-de-trabajo.pdf) · [Memoria](docs/memoria.md) · [Trazabilidad](docs/trazabilidad.md) · [Decisiones](docs/decisiones.md)
· [Instrucciones para el agente](CLAUDE.md) · [Enunciado](docs/Practica-SDD-II-Modernizacion-BookStore.pdf)
