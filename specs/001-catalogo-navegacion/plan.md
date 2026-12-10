# Implementation Plan: Catálogo · navegación, categorías y búsqueda

**Branch**: `001-catalogo-navegacion` | **Date**: 2026-12-10 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/001-catalogo-navegacion/spec.md`

## Summary

001 abre el catálogo público:

- portada con el árbol de categorías de dos niveles y los libros destacados;
- página de cada categoría, con sus libros paginados y sus categorías relacionadas;
- búsqueda pública por título, ISBN y autores.

Los listados muestran título, autores, precio de venta y miniatura.

Además, 001 crea la base común que usan 002–004:

- el backend Spring Boot como monolito modular;
- la migración Flyway del catálogo con los datos del legacy normalizados;
- la seguridad con denegación por defecto y CSRF por cookie;
- los errores `problem+json`;
- el contrato OpenAPI;
- con `abcb5-ua`: el frontend Next.js, `compose.yaml` y los recorridos Playwright.

Las decisiones técnicas están en [research.md](research.md), el modelo en
[data-model.md](data-model.md), el contrato en
[contracts/catalogo.openapi.yaml](contracts/catalogo.openapi.yaml) y la validación en
[quickstart.md](quickstart.md).

## Technical Context

**Language/Version**: Java 25 (Temurin 25.0.5+8) en el backend; TypeScript con Node.js 24.21.0 en el
frontend.

**Primary Dependencies**:

- Backend: Spring Boot 4.2.0 (Web MVC, Data JPA, Security, Validation, Actuator), Flyway 12.11.0,
  Spring Modulith 2.2.0 y springdoc-openapi 3.2.1.
- Frontend: Next.js 16.5.1, React 19.3.1 y Tailwind CSS 4.3.3 (R1).

**Storage**: PostgreSQL 18.7. Esquema y datos con Flyway V1–V3 (rango de 001: V1–V9). Importes en
`numeric` (R9).

**Testing**:

- JUnit 5 con Testcontainers (`postgres:18.7-alpine3.25`, `@ServiceConnection`).
- Pruebas de API con MockMvc.
- Prueba de límites con Spring Modulith.
- Vitest en el frontend.
- Playwright con axe en 375, 768 y 1280 px.

**Target Platform**: contenedores Linux con Docker Compose (proxy, frontend, backend y PostgreSQL)
(R12).

**Project Type**: aplicación web, con backend (`backend/`) y frontend (`frontend/`).

**Performance Goals**: con el catálogo inicial (60 libros), los resultados de búsqueda y los listados
aparecen en menos de 1 s (SC-005).

**Constraints**:

- Solo lectura (RULE-017).
- Orden idéntico al del legacy (`COLLATE "C"`, R5).
- Páginas indexables con dirección propia (FR-019, R11).
- WCAG 2.2 AA.
- Imágenes de contenedor fijadas y sin root.

**Scale/Scope**:

- Datos: 60 libros, 14 categorías, 69 autores, 23 relaciones entre categorías.
- Pantallas: portada, categoría y búsqueda.
- API: 5 operaciones GET.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo cumple 001 | Estado |
|---|---|---|
| I. Legacy de solo lectura | `tools/generar-datos-catalogo.py` y `tools/copiar-portadas.sh` leen `legacy/` y escriben fuera de él (en `backend/…/db/migration` y `frontend/public`). El legacy en ejecución solo se consulta en instancias aparte. | ✅ |
| II. Pila fijada y monolito modular | Versiones de la constitución con los parches fijados en R1. Paquete `bookstore`, con módulos `catalogo` y `comun`. Prueba de Spring Modulith en CI (R2). El frontend solo usa la API. | ✅ |
| III. RULE → FR → prueba | P0 de 001: RULE-016 (prueba de base de datos, R6), RULE-017 (prueba de API de solo lectura, R7) y RULE-025 (descartada, fuera de alcance). Pruebas nombradas también para RULE-001 (precio en listados), RULE-007, RULE-013, RULE-027, RULE-028, RULE-030 y RULE-031. En `tasks.md` las pruebas van antes que la implementación. Filas en `docs/trazabilidad.md`, incluido FR-006 sin RULE. | ✅ |
| IV. Importes exactos en el servidor | `numeric(10,2)` y `numeric(5,2)`. `CalculadoraPrecios` con `BigDecimal`, escala 2 y HALF_UP declarados en un solo sitio (D06, R3). El cliente no envía importes. Descuento 0–100 en el esquema. | ✅ |
| V. Seguridad en el backend | Denegación por defecto; solo se abren los `GET` del catálogo, `health` y OpenAPI. CSRF por cookie (D08). Errores sin detalles internos. Imágenes fijadas y sin root. Sin cuentas del legacy (R7, R8, R12). | ✅ |
| VI. Calidad comprobable | Testcontainers con PostgreSQL 18. Migraciones en V1–V3 con las normalizaciones documentadas. Playwright con axe en tres anchos. Estados de carga, error y vacío explícitos. | ✅ |
| VII. Especificar antes de construir | Spec aclarada (etiqueta `001-clarify`). Decisiones transversales en `docs/decisiones.md` (D06–D09). P01, P06 y P07 se cierran aquí y pasan a `docs/decisiones.md` (R1, R11, R12). | ✅ |

**Revisión tras el diseño (fase 1)**: sin cambios. El contrato solo expone lecturas, el modelo usa
`numeric` y restricciones en la base de datos, y no aparecen dependencias entre módulos. La única
desviación de proceso está en *Complexity Tracking*.

## Project Structure

### Documentation (this feature)

```text
specs/001-catalogo-navegacion/
├── plan.md              # este fichero
├── research.md          # fase 0 (R1–R13)
├── data-model.md        # fase 1
├── quickstart.md        # fase 1
├── contracts/
│   └── catalogo.openapi.yaml
├── checklists/requirements.md
├── analysis/            # informes de /speckit-analyze
└── tasks.md             # /speckit-tasks
```

### Source Code (repository root)

```text
backend/                                   # aggg15
├── mvnw, pom.xml, Dockerfile
└── src/
    ├── main/java/bookstore/
    │   ├── BookstoreApplication.java
    │   ├── comun/                         # módulo compartido
    │   │   ├── seguridad/ConfiguracionSeguridad.java   # denegación por defecto, CSRF por cookie
    │   │   └── errores/ManejadorErrores.java           # problem+json en español
    │   └── catalogo/
    │       ├── api/                       # DTO publicados: LibroResumen, CategoriaRaiz, DetalleCategoria, PaginaLibros
    │       ├── precio/CalculadoraPrecios.java          # RULE-001, D06 (002 la amplía con el ahorro)
    │       ├── categorias/                # entidad, repositorio, servicio y controlador
    │       ├── libros/                    # entidad, repositorio, búsqueda, destacados y controlador
    │       └── autores/
    ├── main/resources/
    │   ├── application.yaml               # configuración por variables de entorno
    │   └── db/migration/V1__catalogo_esquema.sql, V2__catalogo_datos.sql, V3__catalogo_secuencias.sql
    └── test/java/bookstore/
        ├── ModulosTest.java               # límites entre módulos (Spring Modulith)
        ├── catalogo/JerarquiaCategoriasIT.java        # RULE-016
        ├── catalogo/CatalogoSoloLecturaIT.java        # RULE-017
        ├── catalogo/MigracionCatalogoIT.java          # RULE-013, RULE-014, FR-012
        ├── catalogo/CategoriasApiIT.java              # RULE-001, RULE-007, RULE-030, RULE-031, FR-005
        ├── catalogo/RelacionadasApiIT.java            # FR-006 (sin RULE)
        ├── catalogo/ContratoOpenApiIT.java            # operaciones del contrato
        ├── catalogo/BusquedaApiIT.java                # RULE-027, FR-008 a FR-010
        ├── catalogo/DestacadosApiIT.java              # RULE-028
        └── catalogo/precio/CalculadoraPreciosTest.java   # RULE-001 (26.67, 63.075 → 63.08)

frontend/                                  # base de abcb5-ua (#19)
├── src/app/page.tsx                       # portada (FR-001, FR-002)
├── src/app/categorias/[id]/page.tsx       # categoría (FR-003 a FR-006)
├── src/app/buscar/page.tsx                # búsqueda (FR-007 a FR-011)
├── src/lib/catalogo.ts                    # tipos y llamadas según el contrato
├── src/simulacion/                        # doble de pruebas temporal (#21); se retira en T041 (analyze C1)
├── public/imagenes/libros/                # 120 imágenes copiadas por tools/copiar-portadas.sh
└── e2e/catalogo.spec.ts                   # recorrido de Catálogo con axe en tres anchos

tools/generar-datos-catalogo.py            # genera V2 a partir de data.sql (aggg15)
tools/generar-simulacion-catalogo.py       # datos de la simulación (abcb5-ua, temporal hasta T041)
tools/copiar-portadas.sh                   # copia las portadas del legacy (aggg15)
compose.yaml, .env.example                 # abcb5-ua (proxy: /api → backend, / → frontend)
```

**Structure Decision**: aplicación web con `backend/` (Maven, monolito modular en el paquete
`bookstore`) y `frontend/` (Next.js App Router, base de #19). Los módulos `carrito` e `identidad` los
añaden 003 y 004 como paquetes hermanos de `catalogo`.

## Reparto de 001 (acordado en #17)

| Trabajo | Responsable | Revisor |
|---|---|---|
| Contrato OpenAPI, modelo de datos y este plan | `aggg15` | `abcb5-ua` |
| Backend base: `pom.xml`, módulos, seguridad, errores, OpenAPI, Actuator y `Dockerfile` | `aggg15` | `abcb5-ua` |
| Migraciones V1–V3, `generar-datos-catalogo.py` y `copiar-portadas.sh` | `aggg15` | `abcb5-ua` |
| API del catálogo y pruebas de RULE-016, RULE-017 y del resto de reglas | `aggg15` | `abcb5-ua` |
| Frontend base (#19), ya hecho | `abcb5-ua` | `aggg15` |
| Pantallas de portada, categoría y búsqueda contra el contrato, primero con datos simulados (lo propuso `abcb5-ua` en #17) | `abcb5-ua` | `aggg15` |
| `compose.yaml`, `.env.example`, proxy y paso de compose en el CI | `abcb5-ua` | `aggg15` |
| Recorrido Playwright de Catálogo con axe en tres anchos | `abcb5-ua` | `aggg15` |

`abcb5-ua` trabaja en `001-base-frontend`, con PR hacia `001-catalogo-navegacion`. La PR final de
001 hacia `main` la revisa `abcb5-ua`.

## Complexity Tracking

| Desviación | Por qué hace falta | Alternativa más simple descartada |
|---|---|---|
| Una rama secundaria (`001-base-frontend`) con PR hacia la rama de 001, no hacia `main` | El reparto de #17 divide 001 entre los dos integrantes y cada parte la tiene que revisar el otro. | Que ambos suban a la misma rama: la PR final de 001 la revisaría alguien que también es autor de parte del código. |
| Tablas de 002 (`comentario`, `resena_editorial`) creadas en la migración de 001 | D07: 002 no necesita otra migración para leer datos del legacy, y la carga del legacy se hace en un solo sitio. | Que 002 las cree en V10–V19: duplicaría la generación a partir de `data.sql`. |
