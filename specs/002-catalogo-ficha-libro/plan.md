# Plan de implementación: Catálogo · Ficha de libro

**Rama**: `002-catalogo-ficha-libro` | **Fecha**: 2026-12-10 | **Especificación**: [spec.md](spec.md)

**Entrada**: `specs/002-catalogo-ficha-libro/spec.md` (aclarada, etiqueta `002-clarify`)

## Resumen

La ficha pública de un libro: datos, autores, importes (precio de lista, descuento, precio de venta y
ahorro), valoración media, comentarios y reseñas editoriales; y, con sesión, comentar y valorar.

Enfoque técnico:

- El backend añade al módulo `catalogo` (que crea 001) un **submódulo `ficha`**: una consulta de
  lectura del libro con sus autores, el ahorro añadido a la `CalculadoraPrecios` que crea 001 en
  `bookstore.catalogo.precio` (RULE-001/002/026, D06), dos listados paginados (comentarios y reseñas) y dos operaciones de escritura
  protegidas (comentar y valorar).
- La migración `V10` añade las valoraciones y el autor del comentario. Las tablas que lee la ficha
  (libro, autor, comentario y reseña) y las restricciones de RULE-014 las trae la migración de 001
  (D07), así que 002 no necesita `V11`.
- El frontend añade la ruta `/libros/[id]` en Next.js, con componentes accesibles y el formato de
  importes en español.
- Las reglas P0 tienen pruebas con su `RULE-xxx` en el nombre: JUnit para los cálculos, Testcontainers
  para datos y permisos, y Playwright con axe para la ficha en 375/768/1280 px.

## Contexto técnico

**Lenguaje/versión**: Java 25 (Temurin) y TypeScript con Node.js 24 LTS.

**Dependencias principales**: Spring Boot 4.2 (Web MVC, Data JPA, Security, Validation), Flyway,
springdoc-openapi; Next.js 16, React, Tailwind CSS. Versiones exactas: las del plan de 001 (P07).

**Almacenamiento**: PostgreSQL 18. Importes `numeric`; tablas del catálogo de 001 (V1–V9, D07) más V10.

**Pruebas**: JUnit 5, Spring Boot Test con Testcontainers (PostgreSQL 18), Playwright con
`@axe-core/playwright`.

**Plataforma**: contenedores Linux con Docker Compose (proxy, frontend, backend y PostgreSQL), de 001.

**Tipo de proyecto**: aplicación web (backend REST + frontend).

**Objetivos de rendimiento**: la ficha completa (datos + primera página de comentarios) responde en
menos de 300 ms p95 con la semilla (60 libros, 88 comentarios, 60 reseñas) en local.

**Restricciones**: ningún importe en coma flotante; el cliente nunca envía importes; denegación por
defecto, solo las lecturas del catálogo son públicas; WCAG 2.2 AA.

**Escala/alcance**: 1 página (ficha) con 4 bloques, 5 endpoints, 2 migraciones.

## Constitution Check

*Puerta: antes de la fase 0 y de nuevo tras el diseño de la fase 1.*

| Principio | Cómo lo cumple este plan | Estado |
|---|---|---|
| I. Legacy de solo lectura | Solo se lee `legacy/BookStore` para citar reglas; las pruebas comparan con valores ya registrados en `BUSINESS_RULES.md` y `docs/memoria.md`. | ✅ |
| II. Pila fijada y monolito modular | Todo el backend va en `catalogo` (submódulo `ficha`), que solo publica DTO. El usuario que comenta o vota se referencia por identificador, sin acceder a entidades de `identidad`. La prueba de límites de 001 cubre el submódulo. | ✅ |
| III. RULE → FR → prueba | Cada P0 (001, 010, 013, 014, 018, 026) tiene una prueba nombrada en `tasks.md`, antes de su implementación; filas en `docs/trazabilidad.md`. | ✅ |
| IV. Importes exactos en el servidor | `CalculadoraPrecios` de 001 (`bookstore.catalogo.precio`, D06) ampliada con el ahorro, con `BigDecimal`, escala 2 y `HALF_UP` (P04, research R1); `numeric` en el esquema; la API no acepta importes. | ✅ |
| V. Seguridad en el backend | GET públicos explícitos; POST/PUT exigen sesión (401) y CSRF; las reseñas no tienen operaciones de escritura (405, o 401/403 antes); errores sin trazas. | ✅ |
| VI. Calidad comprobable | JUnit, Testcontainers, Playwright con axe y tres anchos; migraciones solo en V10–V19. | ✅ |
| VII. Especificar antes de construir | spec aclarada (`002-clarify`); informe de `/speckit-analyze` en `analysis/` antes de implementar. | ✅ |

Sin violaciones: no hace falta *Complexity Tracking*. Revisado de nuevo tras la fase 1: sin cambios.

## Estructura del proyecto

### Documentación (esta funcionalidad)

```text
specs/002-catalogo-ficha-libro/
├── spec.md
├── plan.md              # este fichero
├── research.md          # fase 0
├── data-model.md        # fase 1
├── quickstart.md        # fase 1
├── contracts/
│   └── ficha-libro.openapi.yaml
├── checklists/requirements.md
├── analysis/            # informe de /speckit-analyze
└── tasks.md             # /speckit-tasks
```

### Código fuente (raíz del repositorio)

El paquete base y la estructura común (`backend/`, `frontend/`, `compose.yaml`) los crea 001. 002 solo
añade lo siguiente (paquete base `bookstore`, módulo `bookstore.catalogo`, según el plan de 001):

```text
backend/
├── src/main/java/bookstore/catalogo/ficha/
│   ├── FichaLibroController.java        # GET ficha, comentarios y reseñas; POST comentario; PUT valoración
│   ├── FichaLibroService.java           # API pública del submódulo
│   ├── dto/                             # FichaLibroDto, ImportesDto, ComentarioDto, ResenaDto, ValoracionDto, Pagina<T>
│   └── persistencia/                    # entidades y repositorios propios: Comentario (autor), Valoracion, ResenaEditorial
├── src/main/resources/db/migration/
│   └── V10__ficha_valoraciones_y_autor_comentario.sql
├── src/main/java/bookstore/catalogo/precio/
│   └── CalculadoraPrecios.java          # la crea 001; 002 añade el ahorro (RULE-002)
└── src/test/java/bookstore/catalogo/ficha/
    ├── ../precio/CalculadoraPreciosTest.java  # 002 añade los casos RULE-002 y RULE-026
    ├── FichaLibroApiIT.java             # RULE-013, ficha, 404
    ├── RestriccionesLibroIT.java        # RULE-014
    ├── PermisosFichaIT.java             # RULE-010, RULE-018
    └── ComentariosValoracionesIT.java   # RULE-006, 011, 012

frontend/
├── src/app/libros/[id]/
│   ├── page.tsx                         # ficha (componente de servidor)
│   ├── loading.tsx / not-found.tsx / error.tsx
├── src/components/ficha/
│   ├── DatosLibro.tsx  Importes.tsx  Valoracion.tsx
│   ├── ListaComentarios.tsx  ListaResenas.tsx
│   └── FormularioComentario.tsx  FormularioValoracion.tsx
├── src/lib/formato.ts                   # importes y porcentajes en es-ES (RULE-026)
├── src/lib/formato.test.ts
└── e2e/ficha-libro.spec.ts              # Playwright + axe, 375/768/1280 px (RULE-026, RULE-013)
```

**Decisión de estructura**: aplicación web con `backend/` y `frontend/`, según la constitución y el
esqueleto de 001. 002 no crea módulos nuevos: amplía `catalogo`.

## Complexity Tracking

No aplica: el Constitution Check no tiene violaciones.
