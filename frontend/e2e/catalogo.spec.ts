import { expect, test } from "@playwright/test";
import { comprobarAccesibilidad, comprobarSinDesbordeHorizontal } from "./accesibilidad";

// Recorrido de Catálogo (001, tarea D de abcb5-ua). Con datos simulados de la semilla del legacy
// mientras no existe el backend; con E2E_BASE_URL se ejecuta contra la pila completa.

test.describe("Catálogo", () => {
  test("RULE-031 portada → «Arts & Entertainment» → «Art» → ficha", async ({ page }, info) => {
    await page.goto("/");
    const categorias = page.getByRole("region", { name: "Categorías" });
    await expect(categorias.getByRole("link")).toHaveText([
      "Arts & Entertainment", "Architecture", "Art", "Graphic Design",
      "Business & Technology", "Business & Investing", "Computers & Internet",
      "Fiction", "Literature & Fiction", "Mystery & Thrillers", "Romance",
      "Nonfiction", "History", "Politics",
    ]);
    await comprobarAccesibilidad(page);
    await comprobarSinDesbordeHorizontal(page);

    await categorias.getByRole("link", { name: "Arts & Entertainment" }).click();
    await expect(page).toHaveURL(/\/categorias\/1$/);
    await expect(page.getByRole("heading", { level: 1 })).toHaveText("Arts & Entertainment");
    await expect(page.getByText("18 libros")).toBeVisible();

    await page.getByRole("region", { name: "Subcategorías" }).getByRole("link", { name: "Art", exact: true }).click();
    await expect(page).toHaveURL(/\/categorias\/9$/);
    const libros = page.getByRole("list", { name: "Libros de la categoría" });
    await expect(libros.getByRole("listitem")).toHaveCount(6);
    await expect(libros.getByRole("heading").first()).toHaveText("Collage Unleashed");
    await expect(libros.getByRole("listitem").first()).toContainText("25,22 €");
    await expect(page.getByRole("region", { name: "Categorías relacionadas" }).getByRole("link")).toHaveText([
      "Architecture", "Graphic Design", "History",
    ]);
    await comprobarAccesibilidad(page);
    await comprobarSinDesbordeHorizontal(page);
    await page.screenshot({ path: `test-results/capturas/categoria-art-${info.project.name}.png`, fullPage: true });

    // La ficha es de 002: aquí solo se comprueba que el listado lleva a ella (FR-005).
    await expect(libros.getByRole("link", { name: "Collage Unleashed" })).toHaveAttribute("href", "/libros/22");

    // Dirección propia: recargar muestra lo mismo y Atrás vuelve a la categoría raíz (FR-019).
    await page.reload();
    await expect(page.getByRole("heading", { level: 1 })).toHaveText("Art");
    await page.goBack();
    await expect(page).toHaveURL(/\/categorias\/1$/);
  });

  test("RULE-028 destacados en la portada, por título", async ({ page }) => {
    await page.goto("/");
    const destacados = page.getByRole("list", { name: "Libros destacados" });
    await expect(destacados.getByRole("heading")).toHaveText([
      "Agile Web Development with Rails : A Pragmatic Guide",
      "An Affair with a House",
      "Angels Fall",
      "Collage Unleashed",
      "In the Pink: Dorothy Draper: Americas Most Fabulous Decorator",
      "The Adsense Code: What Google Never Told You About Making Money With Adsense",
    ]);
  });

  test("RULE-027 búsqueda «caravaggio» con dirección propia", async ({ page }, info) => {
    await page.goto("/");
    await page.getByRole("searchbox", { name: /Buscar por título/ }).fill("caravaggio");
    await page.getByRole("button", { name: "Buscar" }).click();
    await expect(page).toHaveURL(/\/buscar\?q=caravaggio$/);
    await expect(page.getByRole("status")).toHaveText("1 libro para «caravaggio»");
    await expect(page.getByRole("list", { name: "Resultados de la búsqueda" }).getByRole("heading")).toHaveText([
      "The Lost Painting: The Quest for a Caravaggio Masterpiece",
    ]);
    await comprobarAccesibilidad(page);
    await comprobarSinDesbordeHorizontal(page);
    await page.screenshot({ path: `test-results/capturas/busqueda-${info.project.name}.png`, fullPage: true });
  });

  test("RULE-030 búsqueda vacía: todo el catálogo en páginas de 10", async ({ page }) => {
    await page.goto("/buscar");
    await expect(page.getByRole("status")).toHaveText("60 libros en el catálogo");
    await expect(page.getByRole("list", { name: "Resultados de la búsqueda" }).getByRole("listitem")).toHaveCount(10);
    const paginacion = page.getByRole("navigation", { name: "Paginación" });
    await paginacion.getByRole("link", { name: "Siguiente" }).click();
    await expect(page).toHaveURL(/\/buscar\?pagina=2$/);
    await expect(paginacion.locator('[aria-current="page"]')).toContainText("2");
  });

  test("RULE-027 sin resultados y % literal", async ({ page }) => {
    await page.goto("/buscar?q=%25");
    await expect(page.getByText("No hay libros que coincidan con «%».")).toBeVisible();
    await comprobarAccesibilidad(page);
  });

  test("categoría inexistente: 404 con mensaje y vuelta a la portada", async ({ page }) => {
    for (const ruta of ["/categorias/99", "/categorias/abc"]) {
      const respuesta = await page.goto(ruta);
      expect(respuesta?.status()).toBe(404);
      await expect(page.getByRole("heading", { name: "Categoría no encontrada" })).toBeVisible();
      await expect(page.getByRole("link", { name: "Volver a la portada" })).toBeVisible();
    }
  });

  test("todo el recorrido se puede hacer con el teclado", async ({ page }) => {
    await page.goto("/");
    const art = page.getByRole("region", { name: "Categorías" }).getByRole("link", { name: "Art", exact: true });
    for (let i = 0; i < 40 && !(await art.evaluate((el) => el === document.activeElement)); i++) {
      await page.keyboard.press("Tab");
    }
    await expect(art).toBeFocused();
    await page.keyboard.press("Enter");
    await expect(page).toHaveURL(/\/categorias\/9$/);
  });
});
