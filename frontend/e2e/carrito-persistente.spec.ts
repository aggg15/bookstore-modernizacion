import { expect, test, type Browser, type BrowserContext, type Page } from "@playwright/test";
import { CAPTURAS, comprobarAccesibilidad, comprobarSinDesbordeHorizontal } from "./accesibilidad";

// 004 · Carrito persistente. Guarda estado en la base de datos: solo contra la pila (E2E_BASE_URL).
test.skip(!process.env.E2E_BASE_URL, "El carrito persistente necesita la pila: define E2E_BASE_URL");

/** Añade por la API, como lo haría la ficha, con las cookies y el token CSRF del navegador. */
async function anadir(page: Page, libroId: number, cantidad: number) {
  await page.request.get("/api/carrito"); // emite CARRITO (si no hay sesión) y XSRF-TOKEN
  const xsrf = (await page.context().cookies()).find((c) => c.name === "XSRF-TOKEN")!.value;
  const r = await page.request.post("/api/carrito/lineas", {
    headers: { "X-XSRF-TOKEN": xsrf },
    data: { libroId, cantidad },
  });
  expect(r.status()).toBe(200);
}

/**
 * «Cerrar el navegador y volver a abrirlo»: un contexto nuevo que solo recibe las cookies con fecha de
 * caducidad. Las cookies de sesión del navegador (expires = -1), como SESION, no pasan.
 */
async function reabrir(browser: Browser, antes: BrowserContext): Promise<BrowserContext> {
  const duraderas = (await antes.cookies()).filter((c) => c.expires > 0);
  await antes.close();
  const despues = await browser.newContext();
  await despues.addCookies(duraderas);
  return despues;
}

test("RULE-022 el carrito del visitante sigue ahí tras cerrar el navegador", async ({ browser, baseURL }, info) => {
  const antes = await browser.newContext({ baseURL });
  const page = await antes.newPage();
  await anadir(page, 1, 2);
  const carrito = (await antes.cookies()).find((c) => c.name === "CARRITO")!;
  // Dura 30 días (FR-003), es HttpOnly y no se lee desde JavaScript (FR-002).
  expect(carrito.expires).toBeGreaterThan(Date.now() / 1000 + 29 * 24 * 3600);
  expect(carrito.httpOnly).toBe(true);

  const despues = await reabrir(browser, antes);
  const otra = await despues.newPage();
  await otra.goto(`${baseURL}/carrito`);
  await expect(otra.getByRole("heading", { level: 1, name: "Mi carrito" })).toBeVisible();
  await expect(otra.getByTestId("total-carrito")).toContainText("53,34 €");
  // RULE-029: el indicador de la cabecera muestra las unidades.
  await expect(otra.getByRole("link", { name: "Mi carrito, 2 artículos" })).toBeVisible();

  await comprobarAccesibilidad(otra);
  await comprobarSinDesbordeHorizontal(otra);
  await otra.screenshot({ path: `${CAPTURAS}/004-visitante-${info.project.name}.png`, fullPage: true });
  await despues.close();
});
