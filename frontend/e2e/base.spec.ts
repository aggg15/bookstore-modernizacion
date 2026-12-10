import { expect, test } from "@playwright/test";
import { CAPTURAS, comprobarAccesibilidad, comprobarSinDesbordeHorizontal } from "./accesibilidad";

test.describe("maquetación común", () => {
  test("la portada es accesible y se adapta al ancho", async ({ page }, info) => {
    await page.goto("/");
    await expect(page.getByRole("heading", { level: 1 })).toBeVisible();
    await expect(page.getByRole("navigation", { name: "Principal" })).toBeVisible();
    await comprobarAccesibilidad(page);
    await comprobarSinDesbordeHorizontal(page);
    await page.screenshot({ path: `${CAPTURAS}/portada-${info.project.name}.png`, fullPage: true });
  });

  test("el enlace para saltar al contenido es el primer foco", async ({ page }) => {
    await page.goto("/");
    await page.keyboard.press("Tab");
    const saltar = page.getByRole("link", { name: "Saltar al contenido" });
    await expect(saltar).toBeFocused();
    await saltar.press("Enter");
    await expect(page.locator("#contenido")).toBeFocused();
  });

  test("una ruta inexistente muestra la página de no encontrado", async ({ page }) => {
    const respuesta = await page.goto("/no-existe");
    expect(respuesta?.status()).toBe(404);
    await expect(page.getByRole("heading", { name: "Página no encontrada" })).toBeVisible();
    await comprobarAccesibilidad(page);
  });

  test("la ruta de salud responde sin depender de la API (T042)", async ({ request }) => {
    const respuesta = await request.get("/salud");
    expect(respuesta.status()).toBe(200);
    expect(await respuesta.json()).toEqual({ estado: "ok" });
  });
});
