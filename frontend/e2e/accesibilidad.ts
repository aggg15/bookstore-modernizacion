import AxeBuilder from "@axe-core/playwright";
import { expect, type Page } from "@playwright/test";

/** Análisis axe con las reglas WCAG 2.x A/AA; falla con infracciones graves o críticas (constitución VI). */
export async function comprobarAccesibilidad(page: Page) {
  const resultado = await new AxeBuilder({ page })
    .withTags(["wcag2a", "wcag2aa", "wcag21a", "wcag21aa", "wcag22aa"])
    .analyze();
  const graves = resultado.violations.filter((v) => v.impact === "serious" || v.impact === "critical");
  expect(graves, graves.map((v) => `${v.id}: ${v.help}`).join("\n")).toEqual([]);
}

/** Sin desplazamiento horizontal en el ancho actual. */
export async function comprobarSinDesbordeHorizontal(page: Page) {
  const desborda = await page.evaluate(() => document.documentElement.scrollWidth > window.innerWidth);
  expect(desborda).toBe(false);
}

/** Carpeta de capturas: fuera de test-results (que Playwright vacía) y separada por entorno. */
export const CAPTURAS = `capturas/${process.env.E2E_BASE_URL ? "pila" : "doble-api"}`;
