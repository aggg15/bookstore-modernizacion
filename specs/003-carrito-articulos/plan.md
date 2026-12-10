# Implementation Plan: Carrito · artículos e importes

**Branch**: `003-carrito-articulos` | **Date**: 2026-12-10 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/003-carrito-articulos/spec.md` (aclarada, etiqueta
`003-clarify`)

## Summary

003 da a cualquier visitante, con o sin cuenta, un carrito:

- añadir un libro desde la ficha, con una cantidad que empieza en 1;
- ver las líneas en orden de alta, con importe unitario congelado, cantidad e importe de línea, y el
  total;
- cambiar cantidades con «+», «−» o escribiéndolas (1–99) y quitar líneas;
- el indicador «Mi carrito» con las unidades, que solo aparece si hay líneas.

Los importes se calculan en el servidor con `BigDecimal`, sobre el precio de venta redondeado de D06,
así que el total coincide siempre con la suma de las líneas. Hay una línea por libro y como mucho 50
líneas.

Técnicamente, 003 añade:

- el módulo `bookstore.carrito`, que obtiene los datos del libro por una consulta publicada del
  catálogo;
- la migración `V20`;
- seis operaciones REST;
- la página `/carrito`, el indicador de la cabecera y el componente `AnadirAlCarrito`, que `abcb5-ua`
  coloca en su ficha.

El carrito se guarda en PostgreSQL y pertenece a una cookie de sesión opaca. 004 la hará duradera y la
asociará al usuario (R3). Detalle en [research.md](research.md), [data-model.md](data-model.md),
[contracts/carrito.openapi.yaml](contracts/carrito.openapi.yaml) y [quickstart.md](quickstart.md).

## Technical Context

**Language/Version**: Java 25 (Temurin 25.0.5+8) en el backend; TypeScript con Node.js 24.21.0 en el
frontend. Son las de 001, sin dependencias nuevas (D12).

**Primary Dependencies**:

- Backend: Spring Boot 4.2.0 (Web MVC, Data JPA, Security, Validation), Flyway, Spring Modulith 2.2.0
  y springdoc-openapi 3.2.1.
- Frontend: Next.js 16.5.1, React 19.3.1 y Tailwind CSS 4.3.3.

**Storage**: PostgreSQL 18.7. `V20__carrito_esquema.sql` crea `carrito` y `linea_carrito` (rango de
003: V20–V29). Importes en `numeric(10,2)`.

**Testing**:

- JUnit 5 con Testcontainers (`postgres:18.7-alpine3.25`) y MockMvc.
- Prueba de propiedades con semilla fija (SC-001).
- Prueba de concurrencia (RULE-019).
- `ModulosTest` (Spring Modulith).
- Vitest en el frontend.
- Playwright con axe en 375, 768 y 1280 px, contra la pila (R10).

**Target Platform**: la pila de `compose.yaml` de 001 (proxy, frontend, backend y PostgreSQL).

**Project Type**: aplicación web (`backend/` y `frontend/`).

**Performance Goals**: añadir, cambiar o quitar y ver el carrito actualizado en menos de 1 s (SC-002).
Son una transacción corta por operación, con la fila del carrito bloqueada.

**Constraints**:

- importes solo en el servidor (constitución IV);
- CSRF en las operaciones que modifican (D08);
- aislamiento entre visitantes (RULE-022);
- cantidad 1–99, una línea por libro y 50 líneas como máximo;
- WCAG 2.2 AA;
- sin tocar el alcance de 004 (R3).

**Scale/Scope**: 2 tablas, 6 operaciones, 1 página, 1 indicador y 1 componente para la ficha.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo cumple 003 | Estado |
|---|---|---|
| I. Legacy de solo lectura | 003 no genera datos a partir del legacy. Las comparaciones con el legacy en ejecución (`RULE-021`, `RULE-005`) se hacen en instancias aparte, sin escribir en `legacy/`. | ✅ |
| II. Pila fijada y monolito modular | Versiones de D12, sin dependencias nuevas. Módulo `carrito` que solo usa interfaces publicadas del catálogo: `catalogo :: api` (`CatalogoConsultas`, R2) y `catalogo :: precio` (escala y redondeo de D06). `ModulosTest` lo verifica. La interfaz solo usa la API y no calcula importes. | ✅ |
| III. RULE → FR → prueba | Cada P0 (RULE-004, 005, 009, 010, 019, 020, 021, 022 y 026) tiene una prueba nombrada, que en `tasks.md` irá antes de su implementación (R10). Filas en `docs/trazabilidad.md` (SC-005). | ✅ |
| IV. Importes exactos en el servidor | `numeric(10,2)`, `BigDecimal` con escala 2. El importe unitario sale de `CalculadoraPrecios` (D06). Línea y total se calculan en `CalculadoraImportesCarrito`. El cliente solo envía `libroId` y `cantidad` (R5). | ✅ |
| V. Seguridad en el backend | Denegación por defecto; se abren solo las 6 operaciones. CSRF por cookie. Cookie `CARRITO` `HttpOnly` con su hash en la base de datos. 404 sin revelar carritos ajenos. `no-store` (R7). | ✅ |
| VI. Calidad comprobable | Testcontainers, concurrencia, propiedades y Playwright con axe en tres anchos. Migración en el rango V20–V29. Estados de carga, error y vacío explícitos. | ✅ |
| VII. Especificar antes de construir | Spec aclarada (`003-clarify`) con 6 decisiones. La frontera con 004 se comunicó en #4 y se registra en `docs/decisiones.md` cuando `abcb5-ua` la confirme (R3). | ✅ |

**Revisión tras el diseño (fase 1)**: sin cambios. El contrato no acepta importes, el modelo tiene las
restricciones en la base de datos (`check`, `unique`) y la única dependencia entre módulos es
`carrito → catalogo.api`.

## Project Structure

### Documentation (this feature)

```text
specs/003-carrito-articulos/
├── plan.md              # este fichero
├── research.md          # fase 0 (R1–R11)
├── data-model.md        # fase 1
├── quickstart.md        # fase 1
├── contracts/
│   └── carrito.openapi.yaml
├── checklists/requirements.md
├── analysis/            # informes de /speckit-analyze
└── tasks.md             # /speckit-tasks
```

### Source Code (repository root)

```text
backend/src/
├── main/java/bookstore/
│   ├── catalogo/api/CatalogoConsultas.java, LibroParaCarrito.java   # consulta publicada (R2)
│   ├── catalogo/libros/ConsultasCatalogo.java                        # implementación con CalculadoraPrecios
│   ├── carrito/                                                      # módulo nuevo
│   │   ├── package-info.java                                         # @ApplicationModule
│   │   ├── CarritoControlador.java                                   # 6 operaciones (contrato)
│   │   ├── CookieCarrito.java                                        # token opaco, hash SHA-256 (R3)
│   │   ├── CarritoServicio.java                                      # reglas, límites y bloqueo (R4)
│   │   ├── CalculadoraImportesCarrito.java                           # RULE-004, RULE-005 (R5)
│   │   ├── Carrito.java, LineaCarrito.java, CarritoRepositorio.java
│   │   └── api/CarritoVista.java, LineaVista.java, NuevaLinea.java, NuevaCantidad.java  # contrato
│   ├── comun/seguridad/ConfiguracionSeguridad.java                   # abre las 6 operaciones (R7)
│   └── comun/errores/ManejadorErrores.java                           # 409 y cuerpo mal formado
├── main/resources/db/migration/V20__carrito_esquema.sql
└── test/java/bookstore/carrito/
    ├── CalculadoraImportesCarritoTest.java   # RULE-004, RULE-005, RULE-026
    ├── ImportesPropiedadesTest.java          # SC-001: 100 carritos al azar
    ├── AnadirAlCarritoIT.java                # RULE-009, RULE-010, RULE-019, RULE-020, FR-005, FR-016
    ├── CantidadesIT.java                     # RULE-021, FR-011, FR-012
    ├── CarritoConcurrenciaIT.java            # RULE-019, RULE-021 (altas y «+» concurrentes)
    ├── AislamientoCarritoIT.java             # RULE-022, FR-013, FR-014
    └── ContratoCarritoIT.java                # operationId del contrato

frontend/src/
├── lib/carrito.ts                            # tipos y llamadas según el contrato
├── app/carrito/page.tsx                      # página del carrito (noindex)
├── components/carrito/
│   ├── TablaCarrito.tsx, LineaCarrito.tsx, ResumenCarrito.tsx
│   ├── IndicadorCarrito.tsx                  # sustituye al enlace fijo de la cabecera (FR-017)
│   └── AnadirAlCarrito.tsx                   # para la ficha de 002 (FR-001)
└── e2e/carrito.spec.ts                       # recorrido con axe en tres anchos, contra la pila
```

**Structure Decision**: aplicación web sobre la base de 001. El backend añade el módulo hermano
`bookstore.carrito`. El frontend añade la ruta `/carrito` y componentes en `components/carrito/`.
`Cabecera.tsx` de 001 cambia su enlace fijo «Mi carrito» por `IndicadorCarrito`.

## Reparto de 003

Es una propuesta pendiente de que `abcb5-ua` la confirme en #4. El detalle y las pistas en paralelo
están en [reparto.md](reparto.md).

| Trabajo | Responsable | Revisor |
|---|---|---|
| Plan, contrato, modelo, migración V20 y backend del carrito, incluido `CatalogoConsultas` (R2) | `aggg15` | `abcb5-ua` |
| `lib/carrito.ts`, página `/carrito`, `IndicadorCarrito` y `AnadirAlCarrito`, con Vitest (rama `003-frontend-carrito`) | `abcb5-ua` | `aggg15` |
| Recorridos Playwright del carrito con axe | `abcb5-ua` | `aggg15` |
| Colocar `AnadirAlCarrito` en la ficha (FR-011 de 002) | `abcb5-ua` | `aggg15` |
| Guía de validación, trazabilidad, D13, analyze y PR final | `aggg15` | `abcb5-ua` |

## Complexity Tracking

| Desviación | Por qué hace falta | Alternativa más simple descartada |
|---|---|---|
| Cookie propia `CARRITO`, con su hash en la base de datos, en lugar de la sesión HTTP | Clarify Q1: el carrito sobrevive a reinicios, y el backend de 001 no guarda sesión (`STATELESS`) | `HttpSession` en memoria: pierde el carrito al reiniciar |
| Bloqueo de la fila del carrito en cada operación | RULE-019 y RULE-021: un carrito por visitante y cambios relativos sin pisarse | Sin bloqueo: las altas o los «+» concurrentes pierden actualizaciones o crean dos carritos |
