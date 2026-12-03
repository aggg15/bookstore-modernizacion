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

_Pendiente: se completará con la especificación 001._ El objetivo es arrancar en una máquina limpia con:

```sh
cp .env.example .env
docker compose up -d --build
```

Usuarios de prueba y cómo ejecutar las pruebas: _pendiente_.

## Documentación

[Plan de trabajo (PDF)](docs/plan-de-trabajo.pdf) · [Memoria](docs/memoria.md) · [Trazabilidad](docs/trazabilidad.md) · [Decisiones](docs/decisiones.md)
· [Instrucciones para el agente](CLAUDE.md) · [Enunciado](docs/Practica-SDD-II-Modernizacion-BookStore.pdf)
