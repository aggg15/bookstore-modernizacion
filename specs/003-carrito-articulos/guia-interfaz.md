# Guía para la interfaz de 003 (pista B, `abcb5-ua`)

Esta guía no sustituye a nada: completa [tasks.md](tasks.md) (T018, T023–T025, T027, T030, T032–T035 y
T042) con lo que no está escrito en otro sitio. Es lo que hay que saber del backend, ya terminado en
`003-carrito-articulos`, y del frontend de 001 para conectarlos. Las decisiones de diseño de la
interfaz son tuyas, mientras cumplan los FR. Si algo no encaja con el contrato, dilo en la PR y se
cambia el contrato, no se rodea.

## 1. Rama y arranque

```bash
git fetch origin && git switch -c 003-frontend-carrito origin/003-carrito-articulos
cp .env.example .env                       # pon tu propia POSTGRES_PASSWORD
docker compose up -d --build --wait        # pila completa en http://localhost:8000
```

- **La PR** va hacia `003-carrito-articulos`, no hacia `main`. La reviso yo y se integra con merge
  commit.
- **`npm run dev` no basta para probar el carrito.** En el navegador, `pedirApi` llama a `/api/...`
  relativo, y en `localhost:3000` no hay proxy, así que esas llamadas dan 404 de Next. Tienes tres
  opciones:
  - **Vitest** con `fetch` o `@/lib/carrito` simulados. Es lo que piden T018 y la mayor parte del
    trabajo.
  - **La pila**: `docker compose up -d --build --wait frontend` tras cada cambio, y abrir
    `http://localhost:8000`.
  - **Una reescritura `/api/:path*` → `API_URL`** en `next.config.ts`, solo para desarrollo, si te
    compensa. Es decisión tuya. Si la añades, que no cambie el comportamiento con el proxy de
    compose.

## 2. Contrato, en TypeScript

La fuente es [contracts/carrito.openapi.yaml](contracts/carrito.openapi.yaml). Estos tipos son su
traducción directa:

```ts
export interface LineaCarrito {
  id: number;            // id de la línea: el que va en las rutas /lineas/{lineaId}/…
  libroId: number;       // para el enlace a la ficha: /libros/{libroId}
  titulo: string;
  miniatura: string | null;   // p. ej. "/imagenes/libros/1-mini.jpg"
  importeUnitario: string;    // "26.67": formatear con formatearImporte, nunca operar
  cantidad: number;           // 1–99
  importeLinea: string;       // "53.34"
}

export interface Carrito {
  lineas: LineaCarrito[];     // ya vienen en orden de alta (FR-009); no reordenar
  unidades: number;           // para el indicador (FR-017)
  total: string;              // "116.42"; "0.00" si está vacío
  moneda: "EUR";
  limites: { cantidadMaxima: 99; lineasMaximas: 50 };
}
```

| Función (`lib/carrito.ts`) | Petición | Cuerpo |
|---|---|---|
| `obtenerCarrito()` | `GET /carrito` | — |
| `anadirAlCarrito(libroId, cantidad)` | `POST /carrito/lineas` | `{ libroId, cantidad }` (ambos obligatorios) |
| `incrementar(lineaId)` | `POST /carrito/lineas/{lineaId}/incremento` | — |
| `decrementar(lineaId)` | `POST /carrito/lineas/{lineaId}/decremento` | — (en 1 quita la línea) |
| `cambiarCantidad(lineaId, cantidad)` | `PUT /carrito/lineas/{lineaId}/cantidad` | `{ cantidad }` |
| `quitar(lineaId)` | `DELETE /carrito/lineas/{lineaId}` | — |

- **Todas devuelven el `Carrito` completo.** Pinta siempre el que devuelve el servidor y no calcules
  nada en el navegador (FR-008).
- **Usa `pedirApi`** de `lib/api.ts`. Ya envía las cookies y la cabecera `X-XSRF-TOKEN`, que saca de
  la cookie `XSRF-TOKEN`.
- **La cookie `XSRF-TOKEN` llega con la primera respuesta del backend.** Por eso el indicador de la
  cabecera hace `GET /carrito` al cargar: así el primer «Añadir» ya la tiene. Si `pedirApi` no
  encuentra la cookie, el backend responde 403.
- **Solo desde el navegador**, en componentes `"use client"`. La cookie `CARRITO` es `HttpOnly` y los
  componentes de servidor no la tienen (research R9).
- **Evento de cambio:** después de cada operación correcta, emite
  `window.dispatchEvent(new CustomEvent("carrito-cambiado", { detail: carrito }))`. El indicador usa
  `detail.unidades` sin volver a pedir el carrito.

## 3. Errores (`problem+json`, clase `ErrorApi`)

Muestra siempre `error.problema.title`, más `detail` si lo hay. Esto es lo que puede llegar:

| Estado | `title` | Cuándo | Qué hacer en la interfaz |
|---|---|---|---|
| 400 | «Parámetros no válidos» | cantidad fuera de 1–99 o no entera; `errores[0].campo = "cantidad"` y `mensaje = "Debe ser un número entero entre 1 y 99."` | mensaje junto al campo; el carrito no ha cambiado |
| 403 | «Acceso denegado» | falta el token CSRF | mensaje genérico con «Reintentar» |
| 404 | «Libro no encontrado» | al añadir un libro que no existe | mensaje |
| 404 | «La línea ya no está en el carrito» | línea ya quitada (otra pestaña) | mensaje y volver a pedir el carrito |
| 409 | «Cantidad máxima alcanzada» | pasaría de 99 | mensaje; la cantidad no cambia |
| 409 | «Carrito lleno» | 51.º libro distinto | mensaje |

- **Validación en el navegador:** el campo puede llevar `min` y `max` como ayuda, pero la que manda es
  la del servidor. Envía lo que escriba la persona y muestra el 400 si llega.
- **Fallo de red:** muestra el error y el último carrito que se mostró (caso límite «Fallo del
  servicio»).

## 4. Piezas y textos

- **`/carrito` (T025).**
  - `page.tsx` es de servidor y solo exporta `metadata` (`title: "Mi carrito"`,
    `robots: { index: false }`). Renderiza un componente de cliente que hace el trabajo: `metadata` no
    se puede exportar desde `"use client"`.
  - Para los estados reutiliza `Cargando`, `MensajeError` y `Vacio` de `components/estado/`.
- **Tabla (T025 y T030).**
  - `caption` «Libros en tu carrito».
  - Columnas: libro (miniatura con `alt=""`, porque el título ya va al lado, y el título enlazado a
    `/libros/{libroId}`), precio unitario, cantidad, importe y una acción.
  - El total va fuera de la tabla, en una región `aria-live="polite"`.
  - A 375 px no puede haber desbordamiento horizontal: `comprobarSinDesbordeHorizontal`. Si hace
    falta, la tabla puede pasar a tarjetas en móvil.
- **Botones de línea (T030).**
  - «−» con `aria-label="Quitar una unidad de {título}"` y «+» con
    `aria-label="Añadir una unidad de {título}"`.
  - «Quitar» con `aria-label="Quitar {título} del carrito"`.
  - El campo de cantidad lleva una etiqueta accesible («Cantidad de {título}») y se envía con Intro o
    al salir del campo (`blur`), solo si ha cambiado.
- **`AnadirAlCarrito` (T024).**
  - Props `{ libroId: number; titulo: string }`.
  - Campo «Cantidad» con valor inicial 1.
  - Botón «Añadir al carrito», desactivado mientras espera la respuesta: evita el doble clic.
  - Confirmación en `role="status"`: «Añadido: {N} × {título}» con enlace «Ver mi carrito» a
    `/carrito`.
- **`IndicadorCarrito` (T034).**
  - Con `unidades > 0` muestra el enlace a `/carrito` con el texto visible «Mi carrito (N)» y
    `aria-label="Mi carrito, N artículos"`. Con 1, «1 artículo».
  - Con 0 no se muestra nada (RULE-029).
  - **Si la petición falla, no se muestra nada y no se lanza error.** Con el doble de la API de #22,
    `/api/carrito` no existe, y los recorridos de Catálogo deben seguir pasando.
  - Cambiar `Cabecera.tsx` obliga a cambiar `Cabecera.test.tsx`, que hoy espera el enlace fijo «Mi
    carrito». Con el carrito vacío ya no se muestra.

## 5. Recorridos Playwright (T018, T027, T032 y T033)

Todos en `frontend/e2e/carrito.spec.ts`, con `comprobarAccesibilidad` y
`comprobarSinDesbordeHorizontal` de `e2e/accesibilidad.ts`. Los tres anchos ya son proyectos de
`playwright.config.ts`.

```ts
import { expect, test, type Page } from "@playwright/test";
import { comprobarAccesibilidad, comprobarSinDesbordeHorizontal } from "./accesibilidad";

// El carrito guarda estado: solo contra la pila (research R10), nunca contra el doble de #22.
test.skip(!process.env.E2E_BASE_URL, "El carrito necesita la pila: define E2E_BASE_URL");

/** Añade por la API, como lo haría la ficha, con la cookie CARRITO y el token CSRF del navegador. */
async function anadir(page: Page, libroId: number, cantidad: number) {
  await page.request.get("/api/carrito");                       // emite CARRITO y XSRF-TOKEN
  const xsrf = (await page.context().cookies()).find((c) => c.name === "XSRF-TOKEN")!.value;
  const r = await page.request.post("/api/carrito/lineas", {
    headers: { "X-XSRF-TOKEN": xsrf },
    data: { libroId, cantidad },
  });
  expect(r.status()).toBe(200);
}
```

- **Cada test tiene un contexto de navegador nuevo**, es decir, un visitante nuevo con su carrito
  vacío, así que pueden ejecutarse en paralelo.
- **Ejecución contra la pila:**

  ```bash
  E2E_BASE_URL=http://localhost:8000 npm run e2e -- carrito
  ```

- **Datos que puedes dar por fijos** (catálogo migrado, D06):

| Libro | Título | Precio de venta |
|---|---|---|
| 1 | Materials, Structures, and Standards : All the Details Architects Need to Know But Can Never Find | 26,67 € |
| 2 | Architectural Graphic Standards for Residential Construction | 63,08 € |
| 11 | Agile Web Development with Rails : A Pragmatic Guide | 55,15 € (× 2 = 110,30 €; el legacy mostraba 110,31) |
| 22 | Collage Unleashed | 25,22 € |

  Ejemplos: 1 × 2 → 53,34 €; con 2 × 1 → total 116,42 € y «Mi carrito (3)»; 1 × 3 y «+» → 106,68 €.

## 6. Ficha (T042, cuando 002 esté en `main`)

Coloca `<AnadirAlCarrito libroId={libro.id} titulo={libro.titulo} />` donde reserva tu FR-011. En tu
recorrido de la ficha, `test('RULE-019 añadir desde la ficha')`: añadir con cantidad 2, ver la
confirmación, ver «Mi carrito (2)» en la cabecera y comprobar la línea en `/carrito`. Ese recorrido
también va solo contra la pila.

## 7. Al terminar

- **Pruebas:** `npm test`, `npm run lint`, `npm run typecheck` y los recorridos contra la pila, todo
  en verde. Pega la salida en la PR.
- **`tasks.md`:** marca `[x]` tus tareas.
- **Commits:** pequeños, del estilo `feat(003): página del carrito con tabla y total (T025)`.
