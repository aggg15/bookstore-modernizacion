# F6 · Comparación con el legacy (issue #10)

**Fecha:** 2026-12-10, por `abcb5-ua`.

**Legacy:** una copia aparte del zip original de Moodle, levantada con su `compose.yaml` en `http://localhost:8088` (proyecto `bs-legacy-ana`). No se ha usado `legacy/`, que no se toca, ni la instancia de `aggg15`.

**Pila nueva:** la pila desechable `docker compose -p bs-ana` en `http://localhost:18040`, con 001, 002 (historias 1–3), 003 y 004.

**Cómo se hace:**

- **Números:** `docs/evidencias/f6-comparar-legacy.py`. La salida está en [`comparacion.txt`](comparacion.txt).
- **Capturas:** Playwright a 1280 px.
- **Credenciales:** no se ha iniciado sesión en el legacy ni se han usado sus credenciales. Para el carrito del legacy se abre directamente la URL de `page4`, la del botón «Buy», que el legacy no protege. Es el defecto de RULE-010.

## Resultado

| Comprobación | Legacy | Nueva | ¿Igual? |
|---|---|---|---|
| Libro 1: lista / descuento / venta / ahorro | 30.00 / 11.10 / 26.67 / (3.33) | 30,00 € / 11,1 % / 26,67 € / 3,33 € | Sí |
| Libro 2 | 145.00 / 56.50 / 63.08 / (81.92) | 145,00 € / 56,5 % / 63,08 € / 81,92 € | Sí |
| Libro 11 | 70.35 / 21.60 / 55.15 / (15.20) | 70,35 € / 21,6 % / 55,15 € / 15,20 € | Sí |
| Carrito: libro 1 × 2 | 53.34 | 53,34 € | Sí |
| Carrito: libro 2 × 1 | 63.08 | 63,08 € | Sí |
| Carrito: libro 11 × 2 | **110.31** | **110,30 €** | No: corrección D06 |
| Total del carrito | 226.72 (sus líneas suman 226.73) | 226,72 € (las líneas suman 226,72) | Sí |

El legacy no muestra el ahorro: entre paréntesis va el que se deduce de lista − venta (RULE-002).

## Diferencias, explicadas

Cada una es un cambio intencionado o una corrección registrada en la spec, en `docs/decisiones.md` o en `docs/trazabilidad.md`.

1. **Importe de línea del libro 11 × 2: 110,31 → 110,30.**
   - **Por qué cambia:** el legacy multiplica el precio sin redondear (55,1544…) y después redondea la línea. La nueva multiplica el precio de venta ya redondeado (55,15 × 2).
   - **Cómo se arregla:** corrección D06 (003, RULE-004/RULE-005). Con ella, las líneas suman exactamente el total.
   - **Prueba de la incoherencia del legacy:** su total es 226,72, pero sus líneas suman 226,73.
2. **Formato de los importes: «€ 63.08» → «63,08 €», y el descuento como porcentaje «56,5 %».** Cambio intencionado de RULE-026 (formato español), en 001 y 002.
3. **Ahorro visible: «Ahorras 81,92 €».** RULE-002. El legacy lo calcula, pero no lo muestra en la ficha.
4. **Comentar y valorar.**
   - **Legacy:** la valoración («Rate») se puede usar sin sesión, y «Buy» y «Comment» solo se ocultan en la interfaz.
   - **Nueva:** un visitante ve «Inicia sesión para comentar o valorar», y el servidor responde 401 a cualquier escritura sin sesión.
   - **Justificación:** cambio intencionado de RULE-010 (002 FR-016).
5. **Carrito del visitante.**
   - **Legacy:** el carrito vive en la sesión HTTP y se pierde al caducar.
   - **Nueva:** se guarda 30 días con la cookie `CARRITO` y, al iniciar sesión, se combina con el de la cuenta.
   - **Justificación:** cambio intencionado de RULE-019/RULE-022 (004, D13 y D14).
6. **Sin «Sign Up» ni «Confirm».**
   - **Por qué:** el registro de cuentas y los pedidos están fuera de alcance (CLAUDE.md). Solo hay cuentas de prueba (D17) y no hay «Confirmar pedido» (D20).
   - **Qué se ve:** el legacy muestra «Confirm» en «My Cart»; la nueva no.
7. **«Añadir al carrito» en la ficha.**
   - **Estado:** llega con T042 de 003 (#29, integrada en `main`). Las capturas `nueva-libro-1/2/11.png` se repitieron el 2026-12-14, a 1280 px, sobre la pila de la máquina limpia de `main` (`f0b65d0`, ver `../f6-maquina-limpia.txt`), y ya muestran el botón. `nueva-carrito.png` es la del 2026-12-10: ese carrito se llenó con `POST /api/carrito/lineas`, y los importes no cambian.
8. **Textos con «\n» literal.** El legacy muestra «\n» en descripciones y comentarios; la nueva los convierte en saltos de línea. Cambio intencionado V11 de 002.
9. **Fechas.** «07/17/2006 12:00:00 AM» → «17 de julio de 2006»: formato español (RULE-026).

## Capturas

| Legacy | Nueva |
|---|---|
| [legacy-libro-1.png](legacy-libro-1.png) | [nueva-libro-1.png](nueva-libro-1.png) |
| [legacy-libro-2.png](legacy-libro-2.png) | [nueva-libro-2.png](nueva-libro-2.png) |
| [legacy-libro-11.png](legacy-libro-11.png) | [nueva-libro-11.png](nueva-libro-11.png) |
| [legacy-carrito.png](legacy-carrito.png) | [nueva-carrito.png](nueva-carrito.png) |
