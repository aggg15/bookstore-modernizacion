import { expect, test, type Browser, type Page } from "@playwright/test";
import { CAPTURAS, comprobarAccesibilidad, comprobarSinDesbordeHorizontal } from "./accesibilidad";

// F6 (#10) · Recorrido cruzado 001 → 002 → 003 → 004 sobre la pila completa: buscar y navegar por
// categorías, ver la ficha, añadir al carrito como visitante, iniciar sesión (el carrito pasa a la
// cuenta), cerrar sesión y volver a entrar. Una cuenta por ancho (cliente7–cliente9, D17).
test.skip(!process.env.E2E_BASE_URL, "El recorrido cruzado necesita la pila: define E2E_BASE_URL");

const CONTRASENA = process.env.E2E_CONTRASENA ?? "prueba-bookstore-004";
const ANCHOS = ["movil-375", "tableta-768", "escritorio-1280"];
const AGILE = "Agile Web Development with Rails : A Pragmatic Guide"; // libro 11
const ARQUITECTURA = "Architectural Graphic Standards for Residential Construction"; // libro 2

/** Deja vacío el carrito de la cuenta, por la API y en un navegador aparte. */
async function vaciarCuenta(browser: Browser, baseURL: string | undefined, usuario: string) {
  const contexto = await browser.newContext({ baseURL });
  const api = contexto.request;
  const xsrf = () => contexto.cookies().then((cs) => cs.find((c) => c.name === "XSRF-TOKEN")!.value);
  await api.get("/api/sesion");
  const r = await api.post("/api/sesion", { headers: { "X-XSRF-TOKEN": await xsrf() }, data: { usuario, contrasena: CONTRASENA } });
  expect(r.status(), `iniciar sesión con ${usuario} (¿E2E_CONTRASENA?)`).toBe(200);
  const { carrito } = (await r.json()) as { carrito: { lineas: { id: number }[] } };
  for (const l of carrito.lineas) await api.delete(`/api/carrito/lineas/${l.id}`, { headers: { "X-XSRF-TOKEN": await xsrf() } });
  await api.delete("/api/sesion", { headers: { "X-XSRF-TOKEN": await xsrf() } });
  await contexto.close();
}

async function anadirDesdeLaFicha(page: Page, titulo: string, cantidad: number) {
  await expect(page.getByRole("heading", { level: 1 })).toHaveText(titulo);
  const precio = page.getByRole("region", { name: "Precio" });
  await precio.getByLabel("Cantidad").fill(String(cantidad));
  await precio.getByRole("button", { name: "Añadir al carrito" }).click();
  await expect(precio.getByRole("status")).toContainText(`Añadido: ${cantidad} × ${titulo}`);
}

async function iniciarSesion(page: Page, usuario: string) {
  await page.getByRole("link", { name: "Iniciar sesión" }).click();
  await page.getByLabel("Usuario").fill(usuario);
  await page.getByLabel("Contraseña").fill(CONTRASENA);
  await page.getByRole("button", { name: "Iniciar sesión" }).click();
}

test("RULE-001 RULE-005 RULE-019 recorrido cruzado: buscar, ficha, carrito de visitante y sesión", async ({ page, browser, baseURL }, info) => {
  test.slow(); // cuatro especificaciones, dos inicios de sesión y axe
  const usuario = `cliente${7 + Math.max(0, ANCHOS.indexOf(info.project.name))}`;
  await vaciarCuenta(browser, baseURL, usuario);

  // 001: buscar desde la portada.
  await page.goto("/");
  await page.getByRole("searchbox", { name: /Buscar por título/ }).fill("Agile");
  await page.getByRole("button", { name: "Buscar" }).click();
  await page.getByRole("link", { name: AGILE }).click();

  // 002: ficha con el precio de venta calculado en el servidor (RULE-001).
  await expect(page).toHaveURL(/\/libros\/11$/);
  await expect(page.getByTestId("precio-venta")).toHaveText("Precio de venta: 55,15 €");
  // 003: añadir dos unidades como visitante.
  await anadirDesdeLaFicha(page, AGILE, 2);
  await expect(page.getByRole("link", { name: "Mi carrito, 2 artículos" })).toBeVisible();

  // 001 → 002: llegar a otro libro por su categoría (desde la ruta de navegación de una ficha).
  await page.goto("/libros/2");
  await page.getByRole("navigation", { name: "Ruta de navegación" }).getByRole("link", { name: "Architecture" }).click();
  await page.getByRole("link", { name: ARQUITECTURA }).click();
  await anadirDesdeLaFicha(page, ARQUITECTURA, 1);

  // 003: el carrito suma las líneas sobre el precio redondeado (RULE-005, D06: 110,30 + 63,08).
  await page.getByRole("link", { name: "Mi carrito, 3 artículos" }).click();
  await expect(page.getByTestId("total-carrito")).toContainText("173,38 €");

  // 004: al iniciar sesión vuelve al carrito y el del visitante pasa a la cuenta (RULE-019).
  await iniciarSesion(page, usuario);
  await expect(page).toHaveURL(/\/carrito$/);
  await expect(page.getByText(`Hola, ${usuario}`)).toBeVisible();
  await expect(page.getByTestId("total-carrito")).toContainText("173,38 €");
  await comprobarAccesibilidad(page);
  await comprobarSinDesbordeHorizontal(page);
  await page.screenshot({ path: `${CAPTURAS}/f6-recorrido-cruzado-${info.project.name}.png`, fullPage: true });

  // 004: al cerrar sesión, el navegador queda como un visitante nuevo, sin carrito.
  await page.getByRole("button", { name: "Cerrar sesión" }).click();
  await expect(page.getByRole("link", { name: "Iniciar sesión" })).toBeVisible();
  await page.goto("/carrito");
  await expect(page.getByText(/Tu carrito está vacío/)).toBeVisible();

  // Y al volver a entrar, el carrito de la cuenta sigue ahí.
  await iniciarSesion(page, usuario);
  await expect(page.getByTestId("total-carrito")).toContainText("173,38 €");
});
