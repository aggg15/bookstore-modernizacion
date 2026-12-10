# Reparto de 003 · Carrito: artículos e importes

**Estado:** propuesta de `aggg15`, pendiente de que `abcb5-ua` la confirme en #4. Sigue el mismo
esquema que 001 (#17): `aggg15` hace el backend y `abcb5-ua` hace la interfaz.

El detalle de cada tarea está en [tasks.md](tasks.md), y lo que necesita la interfaz para conectarse
al backend, en [guia-interfaz.md](guia-interfaz.md); este fichero solo dice quién hace qué, en qué
orden y qué se puede hacer a la vez. Las tareas terminadas se marcan `[x]` en `tasks.md`.

## Resumen

| Integrante | Pista | Tareas | Cuántas |
|---|---|---|---|
| `aggg15` | A · Backend y documentación | T001–T017, T019–T022, T026, T028, T029, T031, T036–T041 | 31 |
| `abcb5-ua` | B · Interfaz | T018, T023–T025, T027, T030, T032–T035, T042, T043 | 12 |

La pista B tiene menos tareas, pero son más largas: incluye tres pantallas, los componentes, las
pruebas de Vitest, los recorridos Playwright con axe y la integración en la ficha.

## Ramas y revisiones

- `aggg15` trabaja en `003-carrito-articulos`.
- `abcb5-ua` trabaja en `003-frontend-carrito`, que sale de `003-carrito-articulos`.
  - Abre una PR hacia `003-carrito-articulos`.
  - La revisa `aggg15` y se integra con merge commit.
- La PR final de 003 hacia `main` la revisa e integra `abcb5-ua` (T043).
- Cada uno revisa lo que hace el otro, como en 001.

## Qué se hace en paralelo

El contrato [contracts/carrito.openapi.yaml](contracts/carrito.openapi.yaml) ya está cerrado. La
interfaz puede programarse contra él desde el primer día, con `fetch` simulado en Vitest. No necesita
esperar al backend.

```text
                 aggg15 (pista A · backend)                    abcb5-ua (pista B · interfaz)
                 ──────────────────────────                    ─────────────────────────────
Paso 0           T001 traer 001 a la rama ─────────────┐
                 T002 módulo carrito                    │
                                                        ▼
Paso 1  ║ en     T003–T006 pruebas base ║         T023 lib/carrito.ts (tipos del contrato)
        ║ para-  T007–T012 V20, consulta del ║     T018 (Vitest) pruebas de AnadirAlCarrito
        ║ lelo   catálogo, importes,         ║     T024 AnadirAlCarrito
        ║        cookie y errores            ║     T025 página /carrito (con fetch simulado)
                                                        │
Paso 2  ║ en     T013–T017 pruebas de la US1 ║    T030 LineaCarrito («+», «−», cantidad, quitar)
        ║ para-  T019–T022 servicio,         ║    T034 IndicadorCarrito en la cabecera
        ║ lelo   controlador y seguridad     ║    T035 estado vacío
                 ── ✔ hito H1: la API de la US1 funciona en la pila ──
Paso 3  ║ en     T026 pruebas de la US2      ║    T018 (e2e) recorrido de la US1 contra la pila
        ║ para-  T028–T029 «+», «−», ║            T027 recorrido de la US2 (tras H2)
        ║ lelo   cantidad y quitar   ║            T032–T033 recorridos de la US3
                 T031 prueba de unidades
                 ── ✔ hito H2: la API completa funciona en la pila ──
Paso 4           T036 guía de validación con reinicio     T042 AnadirAlCarrito en la ficha (cuando 002
                 T037 trazabilidad · T038 memoria              esté integrada)
                 T039 D13 · T040 analyze · T041 PR        T043 revisar e integrar la PR de 003
```

### Pistas paralelas

- **A y B, de principio a fin:** el backend (`backend/`) y la interfaz (`frontend/`) no comparten
  ficheros. Solo se encuentran en el contrato, que no cambia sin avisar al otro en la PR.
- **Dentro de la pista A:**
  - las pruebas base T003, T004, T005 y T006 se pueden escribir a la vez;
  - después, T008 (consulta del catálogo) y T009 (importes);
  - la US2 (T026, T028 y T029) y la prueba de la US3 (T031) se pueden hacer a la vez.
- **Dentro de la pista B:**
  - T024 (`AnadirAlCarrito`), T025 (página) y T034 (indicador) son ficheros distintos;
  - todos dependen de T023 (`lib/carrito.ts`).

### Puntos de encuentro

| Hito | Qué tiene que estar | Qué desbloquea |
|---|---|---|
| H0 · 001 en la rama | #20 integrada en `main` y `main` traído a la rama (T001) | Toda la pista A, y que B parta del frontend de 001 |
| H1 · API de la US1 | T019–T022 en verde en `003-carrito-articulos` | El recorrido Playwright de la US1 (T018 e2e) contra la pila |
| H2 · API completa | T028 y T029 en verde | Los recorridos de la US2 y la US3 (T027, T032 y T033) |
| H3 · Ficha de 002 integrada | PR de 002 en `main` | T042 |

Mientras no llega H1, la pista B avanza con Vitest y con `fetch` simulado. Los recorridos Playwright
necesitan la pila de verdad: el carrito guarda estado, así que no se usa el doble de pruebas de #22
(research R10).

## Orden recomendado

1. `aggg15`: T001 en cuanto se integre #20. Mientras tanto, T003–T006, que no necesitan el código de
   001 para escribirse.
2. `abcb5-ua`: crea `003-frontend-carrito` tras T001 y empieza por T023.
3. Ambos avanzan en paralelo hasta H1. A partir de ahí, `abcb5-ua` activa los recorridos Playwright.
4. `aggg15` cierra la documentación (T036–T041) cuando la PR de la interfaz está integrada en
   `003-carrito-articulos`.
