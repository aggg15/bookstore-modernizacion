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
