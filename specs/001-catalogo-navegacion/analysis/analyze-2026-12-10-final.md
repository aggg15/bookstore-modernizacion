# Informe de `/speckit-analyze` · 001 · 2026-12-10 (final, T047)

Este informe revisa `spec.md`, `plan.md` y `tasks.md` después de integrar el backend (`aggg15`) y la
#22 (`abcb5-ua`: compose, Playwright contra la pila y retirada de la simulación). Lo contrasta con la
constitución 1.0.0 y con el código de la rama (`26a463a` y `350f0c6`). Sustituye como estado al
informe anterior, `analyze-2026-12-10.md`.

## Hallazgos

| ID | Categoría | Gravedad | Dónde | Resumen | Recomendación |
|---|---|---|---|---|---|
| C1 | Constitución | ~~CRITICAL~~ **Resuelto** | `frontend/src/lib/catalogo.ts`; #22 | La interfaz siempre llama a la API y `frontend/src/simulacion/` ya no existe. Los datos y las reglas del doble están en `frontend/e2e/doble-api/`, que `.dockerignore` excluye de la imagen (comprobado: `grep` sin resultados en `/app`). | Ninguna. |
| U1 | Infraespecificado | MEDIUM | T043; FR-017 | En Next 16.5.1, el texto de «Categoría no encontrada» solo llega en el payload RSC. El estado 404 es correcto y el mensaje se ve con JavaScript. `abcb5-ua` propuso aceptar esa limitación (opción 2) y `aggg15` estuvo de acuerdo en la revisión de #22. | Que `abcb5-ua` anote en T043 que se cierra por esa decisión, con el `test.fixme` como constancia. No bloquea. |
| I1 | Inconsistencia | LOW | `plan.md` (Source Code) | El árbol seguía mencionando `src/simulacion/` como temporal. | **Corregido:** ahora menciona `e2e/doble-api/`. |
| I2 | Inconsistencia | LOW | `quickstart.md` §2 | El arranque no tenía `.env` ni `--wait`, y el puerto del proxy figuraba como incógnita. | **Corregido:** puerto 8000 (`PUERTO_WEB`). |
| N1 | Nota | — | `frontend/e2e/doble-api/servidor.mjs` | El doble de pruebas reproduce el orden y la paginación del contrato. Es aceptable: es un doble de pruebas y no va en la imagen. Los recorridos se repiten contra la pila real en el CI (T040). | Mantener los dos juegos de recorridos en el CI. |

No hay hallazgos CRITICAL ni HIGH abiertos.

## Cobertura

Los 19 FR y los 9 SC tienen al menos una tarea y una prueba. FR-017 ya tiene cobertura completa: el
recorrido «Fallo del servicio» se ejecuta contra el doble, porque las llamadas salen del servidor de Next
y no se pueden interceptar en la pila. La cobertura por regla está en `docs/trazabilidad.md`.

## Constitución

| Principio | Resultado |
|---|---|
| I · Legacy | Cumple. `tools/preparar-legacy.sh` verifica los 1536 ficheros, y el script de comparación con el legacy solo hace GET contra 8088. |
| II · Monolito modular | Cumple. Spring Modulith pasa (`ModulosTest`) y C1 está resuelto. |
| III · RULE → FR → prueba | Cumple. RULE-016 y RULE-017 tienen la prueba en commits anteriores a su implementación (`b0f3ed9` y `f684f6d`); RULE-025 está descartada. |
| IV · Importes | Cumple. `CalculadoraPrecios` usa escala 2 y HALF_UP, y los importes viajan como cadenas calculadas en el servidor. |
| V · Seguridad | Cumple. Denegación por defecto, solo `GET` públicos, CSRF por cookie e imágenes sin root. La contraseña de compose es obligatoria y solo `.env.example` está en Git. |
| VI · Calidad | Cumple. 40 pruebas de backend con PostgreSQL 18; Playwright con axe en tres anchos contra el doble y contra la pila; capturas guardadas siempre. |
| VII · Especificar antes | Cumple. Todo el ciclo está documentado en `docs/memoria.md` §4.1. |

## Métricas

- Tareas: 49. Hechas: 47. Abiertas: T043 (U1) y T049 (revisión e integración de #20).
- CRITICAL: 0 (C1 resuelto) · HIGH: 0 · MEDIUM: 1 · LOW: 2 (corregidos).

## Siguiente paso

#20 puede pasar a revisión. Antes, `abcb5-ua` deja constancia de T043 (U1). Después revisa, aprueba,
integra con merge commit y pone la etiqueta `001-implementada` (T049, D09).
