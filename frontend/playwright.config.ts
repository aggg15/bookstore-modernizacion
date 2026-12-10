import { defineConfig, devices } from "@playwright/test";

// Por defecto arranca el frontend en local con el catálogo simulado; con E2E_BASE_URL se prueba un
// entorno ya levantado (por ejemplo, el compose completo detrás del proxy).
const baseURL = process.env.E2E_BASE_URL ?? "http://localhost:3000";

export default defineConfig({
  testDir: "./e2e",
  fullyParallel: true,
  forbidOnly: !!process.env.CI,
  retries: process.env.CI ? 1 : 0,
  reporter: process.env.CI ? [["list"], ["html", { open: "never" }]] : "list",
  use: { baseURL, trace: "retain-on-failure", locale: "es-ES" },
  projects: [
    { name: "movil-375", use: { ...devices["Desktop Chrome"], viewport: { width: 375, height: 812 } } },
    { name: "tableta-768", use: { ...devices["Desktop Chrome"], viewport: { width: 768, height: 1024 } } },
    { name: "escritorio-1280", use: { ...devices["Desktop Chrome"], viewport: { width: 1280, height: 800 } } },
  ],
  webServer: process.env.E2E_BASE_URL
    ? undefined
    : {
        command: "npm run build && npm run start",
        url: baseURL,
        reuseExistingServer: !process.env.CI,
        timeout: 180_000,
        // Sin backend todavía: catálogo simulado con la semilla del legacy (src/simulacion/).
        env: { CATALOGO_SIMULADO: "1" },
      },
});
