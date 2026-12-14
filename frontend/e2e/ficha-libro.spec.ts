import { expect, test } from "@playwright/test";
import { CAPTURAS, comprobarAccesibilidad, comprobarSinDesbordeHorizontal } from "./accesibilidad";

// Recorrido de la ficha de libro (002, T017 y T023). Solo contra la pila completa: el doble de la API
// de e2e/doble-api/ cubre el contrato de 001 y no se amplía para no repetir más reglas (analyze N1 de 001).
test.describe("Ficha de libro", () => {
  test.skip(!process.env.E2E_BASE_URL, "Necesita la pila completa (E2E_BASE_URL)");

  test("RULE-026 importes del libro 2 en formato español: 63,08 € y 56,5 %", async ({ page }, info) => {
    await page.goto("/libros/2");
    await expect(page.getByRole("heading", { level: 1 })).toHaveText("Architectural Graphic Standards for Residential Construction");
    const precio = page.getByRole("region", { name: "Precio" });
    await expect(precio.getByTestId("precio-venta")).toHaveText("Precio de venta: 63,08 €");
    await expect(precio).toContainText("145,00 €");
    await expect(precio).toContainText("56,5 %");
    await expect(precio).toContainText("81,92 €");
    // SC-005: el precio de venta se ve sin desplazarse.
    const caja = await precio.getByTestId("precio-venta").boundingBox();
    const alto = page.viewportSize()!.height;
    expect(caja!.y + caja!.height).toBeLessThanOrEqual(alto);
    await comprobarAccesibilidad(page);
    await comprobarSinDesbordeHorizontal(page);
    await page.screenshot({ path: `${CAPTURAS}/ficha-libro-2-${info.project.name}.png`, fullPage: true });
  });

  test("RULE-019 añadir desde la ficha", async ({ page }, info) => {
    // 003 FR-001 y T042: cantidad en la propia ficha, confirmación sin salir y «Mi carrito (N)».
    const titulo = "Materials, Structures, and Standards : All the Details Architects Need to Know But Can Never Find";
    await page.goto("/libros/1");
    const precio = page.getByRole("region", { name: "Precio" });
    const cantidad = precio.getByRole("spinbutton", { name: "Cantidad" });
    await expect(cantidad).toHaveValue("1");
    await cantidad.fill("2");
    await precio.getByRole("button", { name: "Añadir al carrito" }).click();
    await expect(precio.getByRole("status")).toContainText(`Añadido: 2 × ${titulo}`);
    await expect(page).toHaveURL(/\/libros\/1$/);
    const cabecera = page.getByRole("navigation", { name: "Principal" });
    await expect(cabecera.getByRole("link", { name: "Mi carrito, 2 artículos" })).toHaveText("Mi carrito (2)");
    await comprobarAccesibilidad(page);
    await comprobarSinDesbordeHorizontal(page);
    await page.screenshot({ path: `${CAPTURAS}/ficha-anadir-${info.project.name}.png`, fullPage: true });

    await precio.getByRole("link", { name: "Ver mi carrito" }).click();
    const linea = page.getByRole("table", { name: "Libros en tu carrito" }).getByRole("row").filter({ hasText: titulo });
    await expect(linea).toContainText("26,67 €");
    await expect(linea).toContainText("53,34 €");
  });

  test("RULE-013 el ISBN se muestra con 10 caracteres y sin espacios", async ({ page }) => {
    await page.goto("/libros/1");
    await expect(page.getByTestId("isbn")).toHaveText("1592531938");
  });

  test("RULE-001 la ficha del libro 1 coincide con el legacy: 26,67 € con 11,1 % y ahorro 3,33 €", async ({ page }) => {
    await page.goto("/libros/1");
    const precio = page.getByRole("region", { name: "Precio" });
    await expect(precio.getByTestId("precio-venta")).toContainText("26,67 €");
    await expect(precio).toContainText("11,1 %");
    await expect(precio).toContainText("3,33 €");
    await expect(page.getByText("Sin valoraciones")).toBeVisible();
  });

  test("RULE-018 el libro 11 muestra sus comentarios en orden y su reseña, sin editar ni borrar", async ({ page }, info) => {
    await page.goto("/libros/11");
    const comentarios = page.getByRole("list", { name: "Comentarios" }).getByRole("listitem");
    await expect(comentarios).toHaveCount(4);
    const fechas = await page.getByRole("list", { name: "Comentarios" }).locator("time").evaluateAll((ts) => ts.map((t) => t.getAttribute("datetime")!));
    expect([...fechas].sort()).toEqual(fechas);
    await expect(page.getByRole("list", { name: "Reseñas editoriales" }).getByRole("listitem")).toHaveCount(1);
    await expect(page.getByRole("link", { name: /editar|borrar|edit|delete/i })).toHaveCount(0);
    await expect(page.getByRole("button", { name: /editar|borrar|edit|delete/i })).toHaveCount(0);
    await comprobarAccesibilidad(page);
    await comprobarSinDesbordeHorizontal(page);
    await page.screenshot({ path: `${CAPTURAS}/ficha-libro-11-${info.project.name}.png`, fullPage: true });
  });

  test("del listado de «Art» a la ficha y vuelta a la categoría", async ({ page }) => {
    await page.goto("/categorias/9");
    await page.getByRole("link", { name: "Collage Unleashed" }).click();
    await expect(page).toHaveURL(/\/libros\/22$/);
    await expect(page.getByRole("heading", { level: 1 })).toHaveText("Collage Unleashed");
    await expect(page.getByTestId("precio-venta")).toContainText("25,22 €");
    await page.getByRole("navigation", { name: "Ruta de navegación" }).getByRole("link", { name: "Art" }).click();
    await expect(page).toHaveURL(/\/categorias\/9$/);
  });

  test("libro inexistente: 404 con mensaje y vuelta a la portada", async ({ page }) => {
    for (const ruta of ["/libros/99999", "/libros/abc"]) {
      const respuesta = await page.goto(ruta);
      expect(respuesta?.status()).toBe(404);
      await expect(page.getByRole("heading", { name: "Libro no encontrado" })).toBeVisible();
      await expect(page.getByRole("link", { name: "Volver a la portada" })).toBeVisible();
    }
  });

  // --- Historia 3 (T029): comentar y valorar con una cuenta de prueba de 004 ---

  test("RULE-010 un visitante ve la invitación a iniciar sesión para comentar o valorar", async ({ page }) => {
    await page.goto("/libros/4");
    await expect(page.getByRole("link", { name: "Inicia sesión para comentar o valorar" })).toHaveAttribute(
      "href",
      "/iniciar-sesion?volver=%2Flibros%2F4",
    );
    await expect(page.getByLabel("Tu comentario")).toHaveCount(0);
  });

  test("RULE-012 RULE-006 un cliente comenta y valora el libro", async ({ page }, info) => {
    test.slow(); // inicio de sesión, dos envíos y dos análisis axe
    // Un libro y una cuenta por ancho: los tres se ejecutan a la vez (cuentas de 004, D17).
    const indice = Math.max(0, ["movil-375", "tableta-768", "escritorio-1280"].indexOf(info.project.name));
    const libro = 4 + indice;
    const usuario = `cliente${4 + indice}`;
    const contrasena = process.env.E2E_CONTRASENA ?? "prueba-bookstore-004";

    await page.goto(`/libros/${libro}`);
    await page.getByRole("link", { name: "Inicia sesión para comentar o valorar" }).click();
    await page.getByLabel("Usuario").fill(usuario);
    await page.getByLabel("Contraseña").fill(contrasena);
    await page.getByRole("button", { name: "Iniciar sesión" }).click();
    await expect(page).toHaveURL(new RegExp(`/libros/${libro}$`));

    const titulo = page.getByRole("heading", { level: 2, name: /^Comentarios/ });
    const antes = Number((await titulo.textContent())!.match(/\((\d+)\)/)![1]);
    const texto = `Muy útil (${info.project.name}, ${Date.now()})`;
    await page.getByLabel("Tu comentario").fill(texto);
    await page.getByRole("button", { name: "Publicar comentario" }).click();
    await expect(page.getByRole("status").filter({ hasText: "Comentario publicado" })).toBeVisible();
    await expect(titulo).toContainText(`(${antes + 1})`);
    // Los comentarios van del más antiguo al más reciente, 10 por página: el nuevo está en la última.
    await page.goto(`/libros/${libro}?comentarios=${Math.ceil((antes + 1) / 10)}`);
    await expect(page.getByText(texto)).toBeVisible();

    await page.getByRole("radio", { name: "4" }).check();
    await page.getByRole("button", { name: "Valorar" }).click();
    await expect(page.getByRole("status").filter({ hasText: "Valoración guardada" })).toBeVisible();
    await comprobarAccesibilidad(page);
    await comprobarSinDesbordeHorizontal(page);
    await page.screenshot({ path: `${CAPTURAS}/002-comentar-valorar-${info.project.name}.png`, fullPage: true });
  });

  test("la ficha no se queda sin título al volver del inicio de sesión ni al refrescarse tras comentar y valorar (WCAG 2.4.2)", async ({
    page,
  }, info) => {
    test.slow();
    const indice = Math.max(0, ["movil-375", "tableta-768", "escritorio-1280"].indexOf(info.project.name));
    const libro = 7 + indice;
    const contrasena = process.env.E2E_CONTRASENA ?? "prueba-bookstore-004";
    // En cada documento, desde que termina de cargar, anota si un cambio del DOM lo deja sin título.
    // Se mira en una microtarea posterior, cuando ya han respondido todos los observadores de ese
    // cambio: es lo primero que podría ver otra tarea (un lector de pantalla, axe).
    await page.addInitScript(() => {
      const w = window as unknown as { vacios: string[] };
      w.vacios = [];
      addEventListener("load", () => {
        new MutationObserver(() => {
          queueMicrotask(() => {
            if (document.title.trim() === "") w.vacios.push(location.pathname);
          });
        }).observe(document, { subtree: true, childList: true, characterData: true });
      });
    });
    const vacios = () => page.evaluate(() => (window as unknown as { vacios: string[] }).vacios);

    await page.goto(`/libros/${libro}`);
    const titulo = await page.title();
    expect(titulo).toMatch(/· BookStore$/);
    await page.getByRole("link", { name: "Inicia sesión para comentar o valorar" }).click();
    await page.getByLabel("Usuario").fill(`cliente${4 + indice}`);
    await page.getByLabel("Contraseña").fill(contrasena);
    await page.getByRole("button", { name: "Iniciar sesión" }).click();
    await expect(page).toHaveURL(new RegExp(`/libros/${libro}$`));
    await expect(page.getByLabel("Tu comentario")).toBeVisible();
    // Con espera: hasta que llega el de la ficha se conserva el de la página anterior, nunca uno vacío.
    await expect(page).toHaveTitle(titulo);

    await page.getByLabel("Tu comentario").fill(`Título estable (${info.project.name}, ${Date.now()})`);
    await page.getByRole("button", { name: "Publicar comentario" }).click();
    await expect(page.getByRole("status").filter({ hasText: "Comentario publicado" })).toBeVisible();
    await page.getByRole("radio", { name: "5" }).check();
    await page.getByRole("button", { name: "Valorar" }).click();
    await expect(page.getByRole("status").filter({ hasText: "Valoración guardada" })).toBeVisible();
    await page.waitForLoadState("networkidle");

    await expect(page).toHaveTitle(titulo);
    expect(await vacios()).toEqual([]);
  });
});
