import { expect, test, type Page } from "@playwright/test";
import { CAPTURAS, comprobarAccesibilidad, comprobarSinDesbordeHorizontal } from "./accesibilidad";

// El carrito guarda estado: solo contra la pila (research R10), nunca contra el doble de #22.
test.skip(!process.env.E2E_BASE_URL, "El carrito necesita la pila: define E2E_BASE_URL");

/** Añade por la API, como lo haría la ficha, con la cookie CARRITO y el token CSRF del navegador. */
async function anadir(page: Page, libroId: number, cantidad: number) {
  await page.request.get("/api/carrito"); // emite CARRITO y XSRF-TOKEN
  const xsrf = (await page.context().cookies()).find((c) => c.name === "XSRF-TOKEN")!.value;
  const r = await page.request.post("/api/carrito/lineas", {
    headers: { "X-XSRF-TOKEN": xsrf },
    data: { libroId, cantidad },
  });
  expect(r.status()).toBe(200);
}

const TITULO_1 = "Materials, Structures, and Standards : All the Details Architects Need to Know But Can Never Find";
const TITULO_2 = "Architectural Graphic Standards for Residential Construction";

function fila(page: Page, titulo: string) {
  return page.getByRole("table", { name: "Libros en tu carrito" }).getByRole("row").filter({ hasText: titulo });
}

test("RULE-004 RULE-005 el carrito muestra líneas y total", async ({ page }, info) => {
  await anadir(page, 1, 2);
  await anadir(page, 2, 1);
  await page.goto("/carrito");

  await expect(page.getByRole("heading", { level: 1, name: "Mi carrito" })).toBeVisible();
  const linea1 = fila(page, TITULO_1);
  await expect(linea1).toContainText("26,67 €");
  await expect(linea1).toContainText("53,34 €");
  await expect(linea1.getByRole("link", { name: TITULO_1 })).toHaveAttribute("href", "/libros/1");
  await expect(fila(page, TITULO_2)).toContainText("63,08 €");
  await expect(page.getByTestId("total-carrito")).toContainText("116,42 €");

  // Orden de alta (FR-009): el libro 1 antes que el 2.
  const filas = page.getByRole("table", { name: "Libros en tu carrito" }).getByRole("row");
  await expect(filas.nth(1)).toContainText(TITULO_1);
  await expect(filas.nth(2)).toContainText(TITULO_2);

  await comprobarAccesibilidad(page);
  await comprobarSinDesbordeHorizontal(page);
  await page.screenshot({ path: `${CAPTURAS}/carrito-${info.project.name}.png`, fullPage: true });
});

test("RULE-021 «+», «−», escribir y quitar", async ({ page }) => {
  await anadir(page, 1, 3);
  await anadir(page, 2, 1);
  await page.goto("/carrito");
  const linea1 = fila(page, TITULO_1);
  const total = page.getByTestId("total-carrito");
  const anuncio = page.locator("[aria-live=polite]").filter({ has: total });
  await expect(total).toContainText("143,09 €");

  // «+» con el teclado: 3 → 4 (106,68 €).
  await page.getByRole("button", { name: `Añadir una unidad de ${TITULO_1}` }).focus();
  await page.keyboard.press("Enter");
  await expect(linea1).toContainText("106,68 €");
  await expect(anuncio).toContainText("169,76 €");

  // «−» dos veces: 4 → 2 (53,34 €).
  const menos = page.getByRole("button", { name: `Quitar una unidad de ${TITULO_1}` });
  await menos.focus();
  await page.keyboard.press("Enter");
  await expect(linea1).toContainText("80,01 €");
  await page.keyboard.press("Enter");
  await expect(linea1).toContainText("53,34 €");
  await expect(total).toContainText("116,42 €");

  // Escribir 5 y confirmar con Intro (cambio intencionado: el legacy solo tiene «+» y «−»).
  const cantidad = page.getByRole("spinbutton", { name: `Cantidad de ${TITULO_1}` });
  await expect(cantidad).toHaveValue("2");
  await cantidad.fill("5");
  await cantidad.press("Enter");
  await expect(linea1).toContainText("133,35 €");
  await expect(total).toContainText("196,43 €");

  // 100 se rechaza y la cantidad no cambia (FR-003).
  await cantidad.fill("100");
  await cantidad.press("Enter");
  // Se filtra por texto: Next añade su propio role=alert para anunciar las rutas.
  // RULE-009: el mensaje dice qué corregir, sin el detalle técnico de la API.
  await expect(page.getByRole("alert").filter({ hasText: "Parámetros no válidos" })).toHaveText(
    "Parámetros no válidos. Debe ser un número entero entre 1 y 99.",
  );
  await expect(total).toContainText("196,43 €");

  // «Quitar» la línea entera (cambio intencionado: en el legacy solo bajando a 0).
  await page.getByRole("button", { name: `Quitar ${TITULO_1} del carrito` }).focus();
  await page.keyboard.press("Enter");
  await expect(linea1).toHaveCount(0);
  await expect(total).toContainText("63,08 €");

  // «−» en cantidad 1 quita la línea (RULE-021).
  await page.getByRole("button", { name: `Quitar una unidad de ${TITULO_2}` }).click();
  await expect(fila(page, TITULO_2)).toHaveCount(0);
  await expect(total).toContainText("0,00 €");
});

test("RULE-021 axe con los controles de las líneas en los tres anchos", async ({ page }) => {
  await anadir(page, 11, 2);
  await page.goto("/carrito");
  await expect(fila(page, "Agile Web Development with Rails")).toContainText("110,30 €");
  await expect(page.getByRole("button", { name: /^Añadir una unidad de Agile/ })).toBeVisible();
  await comprobarAccesibilidad(page);
  await comprobarSinDesbordeHorizontal(page);
});

test("RULE-029 «Mi carrito» solo con líneas y con las unidades", async ({ page }) => {
  const cabecera = page.getByRole("navigation", { name: "Principal" });
  // Sin cookies, la cabecera pide /api/carrito y /api/sesion a la vez y cada respuesta trae su propio
  // XSRF-TOKEN. Si una llega mientras anadir lee el token y envía el alta, el token ya no coincide con
  // la cookie y el alta da 403 (#38). Por eso se espera a las dos antes de añadir.
  const peticionesCabecera = Promise.all(
    ["/api/carrito", "/api/sesion"].map((ruta) =>
      page.waitForResponse((r) => new URL(r.url()).pathname === ruta && r.request().method() === "GET"),
    ),
  );
  await page.goto("/");
  await peticionesCabecera;
  await expect(cabecera.getByRole("link", { name: "Inicio" })).toBeVisible();
  await expect(cabecera.getByRole("link", { name: /Mi carrito/ })).toHaveCount(0);

  await anadir(page, 1, 2);
  await anadir(page, 2, 1);
  for (const ruta of ["/", "/categorias/9"]) {
    await page.goto(ruta);
    const enlace = cabecera.getByRole("link", { name: "Mi carrito, 3 artículos" });
    await expect(enlace).toHaveText("Mi carrito (3)");
    await expect(enlace).toHaveAttribute("href", "/carrito");
  }

  // Al vaciar el carrito desde su página, el indicador se actualiza sin recargar y desaparece.
  await cabecera.getByRole("link", { name: "Mi carrito, 3 artículos" }).click();
  await page.getByRole("button", { name: `Quitar ${TITULO_1} del carrito` }).click();
  await expect(cabecera.getByRole("link", { name: "Mi carrito, 1 artículo" })).toHaveText("Mi carrito (1)");
  await page.getByRole("button", { name: `Quitar ${TITULO_2} del carrito` }).click();
  await expect(cabecera.getByRole("link", { name: /Mi carrito/ })).toHaveCount(0);
});

test("RULE-005 carrito vacío con total 0,00 €", async ({ page }, info) => {
  await page.goto("/carrito");
  await expect(page.getByText("Tu carrito está vacío")).toBeVisible();
  await expect(page.getByTestId("total-carrito")).toContainText("0,00 €");
  await expect(page.getByRole("table", { name: "Libros en tu carrito" })).toHaveCount(0);
  await expect(page.getByRole("link", { name: "Ver el catálogo" })).toHaveAttribute("href", "/");
  await comprobarAccesibilidad(page);
  await comprobarSinDesbordeHorizontal(page);
  await page.screenshot({ path: `${CAPTURAS}/carrito-vacio-${info.project.name}.png`, fullPage: true });
});
