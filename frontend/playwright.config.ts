import { defineConfig, devices } from "@playwright/test";

// Por defecto arranca el frontend en local contra el doble de la API; con E2E_BASE_URL se prueba un
// entorno ya levantado (el compose completo detrás del proxy).
const baseURL = process.env.E2E_BASE_URL ?? "http://localhost:3000";
const PUERTO_DOBLE = 3101;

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
  // Sin E2E_BASE_URL: el frontend contra el doble de la API (e2e/doble-api/), que solo existe en
  // las pruebas. Con E2E_BASE_URL: la pila completa de compose.yaml.
  webServer: process.env.E2E_BASE_URL
    ? undefined
    : [
        {
          command: `node e2e/doble-api/servidor.mjs ${PUERTO_DOBLE}`,
          url: `http://localhost:${PUERTO_DOBLE}/salud`,
          reuseExistingServer: !process.env.CI,
        },
        {
          command: "npm run build && npm run start",
          url: `${baseURL}/salud`,
          reuseExistingServer: !process.env.CI,
          timeout: 180_000,
          env: { API_URL: `http://localhost:${PUERTO_DOBLE}` },
        },
      ],
});
