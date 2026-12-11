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

// --- Cuentas: el carrito de una cuenta es el mismo en todos los navegadores, y los tres anchos se
// ejecutan a la vez. Cada recorrido usa una cuenta por ancho (research R11, D17).
const CONTRASENA = process.env.E2E_CONTRASENA ?? "prueba-bookstore-004";
const ANCHOS = ["movil-375", "tableta-768", "escritorio-1280"];

function cuenta(primera: number, proyecto: string) {
  return `cliente${primera + Math.max(0, ANCHOS.indexOf(proyecto))}`;
}

/** Deja vacío el carrito de la cuenta, por la API y en un navegador aparte. */
async function vaciarCuenta(browser: Browser, baseURL: string | undefined, usuario: string) {
  const contexto = await browser.newContext({ baseURL });
  const api = contexto.request;
  await api.get("/api/sesion");
  const xsrf = () => contexto.cookies().then((cs) => cs.find((c) => c.name === "XSRF-TOKEN")!.value);
  const r = await api.post("/api/sesion", {
    headers: { "X-XSRF-TOKEN": await xsrf() },
    data: { usuario, contrasena: CONTRASENA },
  });
  expect(r.status(), `iniciar sesión con ${usuario} (¿E2E_CONTRASENA?)`).toBe(200);
  const { carrito } = (await r.json()) as { carrito: { lineas: { id: number }[] } };
  for (const linea of carrito.lineas) {
    await api.delete(`/api/carrito/lineas/${linea.id}`, { headers: { "X-XSRF-TOKEN": await xsrf() } });
  }
  await api.delete("/api/sesion", { headers: { "X-XSRF-TOKEN": await xsrf() } });
  await contexto.close();
}

/** Inicia sesión desde la cabecera, como un cliente, y vuelve a la página de partida. */
async function iniciarSesionDesdeCabecera(page: Page, usuario: string, contrasena = CONTRASENA) {
  await page.getByRole("link", { name: "Iniciar sesión" }).click();
  await expect(page).toHaveURL(/\/iniciar-sesion\?volver=/);
  await page.getByLabel("Usuario").fill(usuario);
  await page.getByLabel("Contraseña").fill(contrasena);
  await page.getByRole("button", { name: "Iniciar sesión" }).click();
}

test("RULE-019 iniciar sesión combina el carrito y vuelve a la página", async ({ browser, baseURL }, info) => {
  test.slow(); // dos navegadores, dos inicios de sesión y dos análisis axe: tarda unos 15 s
  const usuario = cuenta(1, info.project.name);
  await vaciarCuenta(browser, baseURL, usuario);

  // Navegador A: el libro 1 × 2 como visitante pasa a la cuenta al iniciar sesión.
  const a = await browser.newContext({ baseURL });
  const pa = await a.newPage();
  await anadir(pa, 1, 2);
  await pa.goto("/libros/1");
  await iniciarSesionDesdeCabecera(pa, usuario);
  await expect(pa).toHaveURL(/\/libros\/1$/);
  await expect(pa.getByText(`Hola, ${usuario}`)).toBeVisible();
  await a.close();

  // Navegador B: el libro 2 × 1 como visitante; primero una contraseña incorrecta.
  const b = await browser.newContext({ baseURL });
  const page = await b.newPage();
  await anadir(page, 2, 1);
  await page.goto("/libros/2");
  await iniciarSesionDesdeCabecera(page, usuario, "no-es-esta");
  await expect(page.getByRole("alert").filter({ hasText: "Usuario o contraseña incorrectos" })).toBeVisible();
  await comprobarAccesibilidad(page);
  await comprobarSinDesbordeHorizontal(page);
  await page.screenshot({ path: `${CAPTURAS}/004-iniciar-sesion-error-${info.project.name}.png`, fullPage: true });

  await page.getByLabel("Contraseña").fill(CONTRASENA);
  await page.getByRole("button", { name: "Iniciar sesión" }).click();
  await expect(page).toHaveURL(/\/libros\/2$/);
  await expect(page.getByText(`Hola, ${usuario}`)).toBeVisible();
  await expect(page.getByRole("link", { name: "Mi carrito, 3 artículos" })).toBeVisible();

  // Las dos líneas: la de la cuenta (libro 1 × 2) y la del visitante (libro 2 × 1), 116,42 € (SC-002).
  await page.goto("/carrito");
  await expect(page.getByTestId("total-carrito")).toContainText("116,42 €");
  await comprobarAccesibilidad(page);
  await comprobarSinDesbordeHorizontal(page);
  await page.screenshot({ path: `${CAPTURAS}/004-combinado-${info.project.name}.png`, fullPage: true });
  await b.close();
});

test("RULE-022 cerrar sesión no deja el carrito a la vista", async ({ browser, baseURL }, info) => {
  const usuario = cuenta(4, info.project.name);
  await vaciarCuenta(browser, baseURL, usuario);
  const contexto = await browser.newContext({ baseURL });
  const page = await contexto.newPage();
  await page.goto("/carrito");
  await iniciarSesionDesdeCabecera(page, usuario);
  await expect(page).toHaveURL(/\/carrito$/);
  await anadir(page, 1, 2); // con sesión: al carrito de la cuenta
  await page.reload();
  await expect(page.getByTestId("total-carrito")).toContainText("53,34 €");

  // Cerrar sesión con el teclado.
  await page.getByRole("button", { name: "Cerrar sesión" }).focus();
  await page.keyboard.press("Enter");
  await expect(page.getByRole("link", { name: "Iniciar sesión" })).toBeVisible();
  await expect(page.getByText(`Hola, ${usuario}`)).toHaveCount(0);
  await expect(page.getByRole("link", { name: /^Mi carrito/ })).toHaveCount(0);
  await expect(page.getByText("Tu carrito está vacío.")).toBeVisible();
  await comprobarAccesibilidad(page);
  await page.screenshot({ path: `${CAPTURAS}/004-sesion-cerrada-${info.project.name}.png`, fullPage: true });

  // La cuenta conserva su carrito para el próximo inicio de sesión.
  await iniciarSesionDesdeCabecera(page, usuario);
  await expect(page).toHaveURL(/\/carrito$/);
  await expect(page.getByTestId("total-carrito")).toContainText("53,34 €");
  await contexto.close();
});
