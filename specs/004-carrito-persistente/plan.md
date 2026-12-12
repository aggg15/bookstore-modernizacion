# Implementation Plan: Carrito persistente

**Branch**: `004-carrito-persistente` | **Date**: 2026-12-10 | **Spec**: [spec.md](spec.md)

**Input**: Feature specification from `/specs/004-carrito-persistente/spec.md` (aclarada, etiqueta
`004-clarify`; decisiones D14 y D15)

## Summary

004 hace que el carrito de 003 dure y pertenezca a alguien:

- **Visitante:** el carrito sigue en el mismo navegador tras cerrarlo y caduca a los 30 días sin
  cambios (US1).
- **Cliente:** inicia sesión con una cuenta de prueba, su carrito de visitante se combina con el de la
  cuenta y lo ve en cualquier navegador (US2).
- **Al cerrar sesión**, o tras 30 minutos sin actividad, el navegador queda como un visitante nuevo
  (US3).

Técnicamente:

- la cookie `CARRITO` de 003 gana `Max-Age` (R1);
- una sesión propia con la cookie `SESION` y la tabla `sesion` (R3, D16);
- cuentas con bcrypt creadas al arrancar desde variables de entorno (R4, D17);
- el carrito pertenece a una cookie **o** a una cuenta (R5);
- la combinación al iniciar sesión, en una transacción con bloqueos (R6);
- la migración `V30` (R10);
- tres operaciones nuevas en `/api/sesion`;
- en el frontend, la página `/iniciar-sesion` y el estado de la sesión en la cabecera.

Detalle en [research.md](research.md), [data-model.md](data-model.md),
[contracts/sesion.openapi.yaml](contracts/sesion.openapi.yaml) y [quickstart.md](quickstart.md).

## Technical Context

**Language/Version**: Java 25 (Temurin 25.0.5+8) y TypeScript con Node.js 24.21.0, como 001 y 003
(D12).

**Primary Dependencies**: las de 001 y 003, sin ninguna nueva.

- Las contraseñas usan el `PasswordEncoder` de Spring Security (bcrypt), que ya viene con
  `spring-boot-starter-security`.
- La tarea de caducidad usa `@Scheduled` de Spring.

**Storage**: PostgreSQL 18.7. `V30__identidad_y_carrito_persistente.sql` (rango V30–V39).

**Testing**:

- JUnit 5 con Testcontainers y MockMvc. El CSRF se envía con cookie y cabecera, nunca con `csrf()`.
- Pruebas de concurrencia (dos inicios de sesión a la vez).
- `ModulosTest`.
- Vitest.
- Playwright con axe en 375, 768 y 1280 px, contra la pila.

**Target Platform**: la pila de `compose.yaml`. Variables nuevas: `CUENTAS_PRUEBA`,
`CUENTAS_PRUEBA_CONTRASENA` y `SESION_COOKIE_SEGURA`.

**Project Type**: aplicación web (`backend/` y `frontend/`).

**Performance Goals**: iniciar sesión y ver el carrito combinado en menos de 2 s (SC-005). bcrypt
con coste 10 tarda unos 100 ms.

**Constraints**:

- D13: no se cambia el comportamiento de 003;
- contraseñas solo con resumen adaptativo (SC-007);
- el carrito solo lo ve su dueño (FR-010);
- CSRF en POST y DELETE de `/api/sesion`;
- WCAG 2.2 AA.

**Scale/Scope**:

- 2 tablas nuevas y 1 ampliada;
- 3 operaciones nuevas y las 6 de 003 con otro propietario;
- 1 página nueva, 2 componentes y 1 tarea programada.

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| Principio | Cómo lo cumple 004 | Estado |
|---|---|---|
| I. Legacy de solo lectura | No migra datos del legacy: las cuentas son nuevas (D15). La revisión de RULE-019 y RULE-022 contra la aplicación en ejecución ya está en la memoria (§2.3). | ✅ |
| II. Pila fijada y monolito modular | Sin dependencias nuevas. La identidad va en `comun.identidad` (módulo abierto, R9). Carrito no depende de nada nuevo. `ModulosTest` lo verifica. | ✅ |
| III. RULE → FR → prueba | RULE-019, RULE-022 (P0 de 004) y RULE-010 tienen pruebas nombradas antes de su implementación en `tasks.md`. Filas en `docs/trazabilidad.md` (SC-006). | ✅ |
| IV. Importes exactos en el servidor | La combinación no recalcula precios: conserva el importe congelado de cada línea (R6). Línea y total, con `CalculadoraImportesCarrito` de 003. | ✅ |
| V. Seguridad en el backend | Denegación por defecto; se abren solo las 3 operaciones de `/api/sesion`. bcrypt, mensaje único y bloqueo tras 5 fallos. Token de sesión nuevo en cada inicio, con su hash en la base de datos. Las cookies son `HttpOnly` y `SameSite=Lax`. CSRF, `no-store` y un 404 que no revela carritos ajenos. | ✅ |
| VI. Calidad comprobable | Testcontainers, concurrencia y Playwright con axe en tres anchos. Migración en V30–V39. Estados de error explícitos en el formulario. | ✅ |
| VII. Especificar antes de construir | Spec aclarada (`004-clarify`, 5 preguntas, D14 y D15). Las decisiones de diseño son D16–D19. | ✅ |

**Revisión tras el diseño (fase 1)**: sin cambios. El contrato no acepta importes. El modelo exige
en la base de datos un único dueño por carrito (`check` y `unique`). La identidad no crea un módulo
funcional nuevo.

## Project Structure

### Documentation (this feature)

```text
specs/004-carrito-persistente/
├── plan.md              # este fichero
├── research.md          # fase 0 (R1–R11)
├── data-model.md        # fase 1
├── quickstart.md        # fase 1
├── contracts/
│   └── sesion.openapi.yaml
├── checklists/requirements.md
├── analysis/            # informes de /speckit-analyze
└── tasks.md             # /speckit-tasks
```

### Source Code (repository root)

```text
backend/src/
├── main/java/bookstore/
│   ├── comun/identidad/                     # pieza mínima de identidad (R9)
│   │   ├── Cliente.java                     # principal: id y nombre de usuario
│   │   ├── Usuarios.java                    # tabla usuario por JDBC: bloqueo y resumen
│   │   ├── ConfiguracionIdentidad.java      # PasswordEncoder (bcrypt)
│   │   ├── Sesiones.java                    # crear, buscar con inactividad y cerrar (R3)
│   │   ├── Autenticacion.java               # bcrypt, mensaje único y bloqueo (R4)
│   │   ├── FiltroSesion.java                # cookie SESION → Cliente en el contexto
│   │   ├── CookieSesion.java
│   │   └── CuentasPrueba.java               # ApplicationRunner (D17)
│   ├── comun/errores/CredencialesIncorrectas.java    # 401 con mensaje único
│   ├── comun/seguridad/ConfiguracionSeguridad.java   # abre /api/sesion y añade el filtro
│   ├── carrito/
│   │   ├── Propietario.java                 # Visitante(hash) | Cuenta(usuarioId) (R5)
│   │   ├── CarritoServicio.java             # recibe Propietario; renueva actualizado_en
│   │   ├── CarritoRepositorio.java          # por hash o por usuario; caducidad (R2)
│   │   ├── CombinacionCarritos.java         # R6
│   │   ├── CaducidadCarritos.java           # @Scheduled (R2), activada por ProgramacionCarrito
│   │   ├── api/Credenciales, EstadoSesion, ResultadoSesion
│   │   ├── CookieCarrito.java               # Max-Age de 30 días (R1)
│   │   ├── CarritoControlador.java          # decide el propietario
│   │   └── SesionControlador.java           # /api/sesion (contrato)
└── main/resources/db/migration/V30__identidad_y_carrito_persistente.sql
└── test/java/bookstore/
    ├── carrito/PersistenciaVisitanteIT.java     # RULE-022 · US1, FR-001–FR-003
    ├── carrito/CombinacionCarritosIT.java       # RULE-019 · US2, FR-006–FR-008
    ├── carrito/SesionCarritoIT.java             # RULE-022 · US3, FR-009, FR-010
    ├── carrito/ConcurrenciaSesionIT.java        # RULE-019 · doble inicio de sesión
    ├── comun/identidad/AutenticacionIT.java     # FR-005, FR-011, FR-012, SC-007
    └── comun/identidad/MigracionIdentidadIT.java

frontend/src/
├── lib/sesion.ts                            # tipos y llamadas del contrato
├── app/iniciar-sesion/page.tsx              # formulario (noindex)
├── components/sesion/
│   ├── FormularioSesion.tsx
│   ├── EstadoSesion.tsx                     # en la cabecera
│   └── AvisosSesion.tsx                     # avisos de la combinación
└── e2e/carrito-persistente.spec.ts          # US1–US3 contra la pila
```

**Structure Decision**: la identidad va en `comun` porque la usan Carrito y Catálogo (historia 3 de
002). Las reglas que mezclan identidad y carrito (combinar, dueño del carrito) están en `carrito`.

## Reparto de 004

| Trabajo | Responsable | Revisor |
|---|---|---|
| Todo 004: plan, backend, frontend, pruebas y documentación | `abcb5-ua` | `aggg15` |

## Complexity Tracking

| Desviación | Por qué hace falta | Alternativa más simple descartada |
|---|---|---|
| Sesión propia (cookie `SESION` y tabla) en lugar de la sesión de Spring (D16) | FR-009 (cerrar invalida), sobrevivir a reinicios y `STATELESS` de 001, sin dependencias nuevas | `HttpSession`: se pierde al reiniciar y obliga a cambiar la política de 001 |
| Tarea programada además de la comprobación en cada acceso (R2) | FR-003 pide que la tienda elimine los carritos caducados aunque nadie vuelva | Solo comprobar al acceder: quedarían filas caducadas para siempre |
