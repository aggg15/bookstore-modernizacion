// Vídeo F6-comparacion: el legacy (izquierda) y la aplicación nueva (derecha), con los mismos pasos a la vez.
// Comprueba los valores que se ven: si uno no sale, falla y no hay vídeo.
// El legacy se arranca desde una copia desechable, nunca desde legacy/. No inicia sesión en él.
// Uso, en frontend/: LEGACY=http://localhost:8089 NUEVA=http://localhost:8000 node demo/comparacion.mjs <salida>
// Deja L1, L2, N1 y N2 en .webm; con ffmpeg se unen L1+L2 y N1+N2 y se ponen lado a lado (hstack).
import { chromium, expect } from "@playwright/test";
const [,, SALIDA] = process.argv; const L = process.env.LEGACY, N = process.env.NUEVA;
const b = await chromium.launch({ slowMo: 80 });
const size = { width: 960, height: 720 };
const abrir = () => b.newContext({ viewport: size, locale: "es-ES", recordVideo: { dir: SALIDA, size } });
async function rotulo(p, lado, titulo, detalle) {
  await p.evaluate(([l, t, d]) => {
    document.getElementById("rotulo-demo")?.remove();
    const c = document.createElement("div"); c.id = "rotulo-demo";
    c.style.cssText = `position:fixed;bottom:0;left:0;right:0;z-index:2147483647;padding:10px 18px;color:#fff;font:600 17px/1.35 system-ui,sans-serif;pointer-events:none;background:${l === "Legacy" ? "rgba(124,45,18,.95)" : "rgba(17,24,39,.95)"}`;
    c.textContent = `${l} · ${t}`; const e = document.createElement("div"); e.style.cssText = "font-weight:400;font-size:15px;margin-top:3px"; e.textContent = d; c.appendChild(e);
    document.documentElement.appendChild(c);
  }, [lado, titulo, detalle]);
}
// Cada paso empieza a la misma hora en los dos vídeos.
const reloj = () => { const t0 = Date.now(); return async (s) => { const f = s * 1000 - (Date.now() - t0); if (f < 0) throw new Error(`paso ${s}: tarde ${-f} ms`); await new Promise((r) => setTimeout(r, f)); }; };
const fichaL = (i) => `${L}/page21.do?kcond4.att60=${i}&pwu8.sortCriteria=att10%3AA&hinu1.sortCriteria=att19%3AA&var6=true&pwu7.sortCriteria=att10%3AA&link=ln67&var10=false&sp=page14`;
const quieto = (p) => p.waitForLoadState("networkidle");
async function anadirL(p, i, n) {
  await p.goto(`${L}/page4.do?fld3_slot=${i}&kcond4.att60=${i}&link=ln15&sp=page21`); await quieto(p);
  await p.locator('[name="fld2_locale"]').fill(String(n)); await rotulo(p, "Legacy", `Añade el libro ${i} × ${n}`, "Por la URL directa de «Buy», que no exige sesión (defecto de RULE-010)");
  await p.waitForTimeout(700); await p.locator('[name="button:ln51"]').first().click(); await quieto(p);
}
async function carritoL(p) { await p.goto(L + "/page14.do"); await quieto(p); await p.getByText("My Cart").first().click(); await expect(p.getByText("total amount")).toBeVisible(); }
async function anadirN(p, i, n) {
  await p.goto(`${N}/libros/${i}`); const r = p.getByRole("region", { name: "Precio" });
  await r.getByLabel("Cantidad").fill(String(n)); await rotulo(p, "Nueva", `Añade el libro ${i} × ${n}`, "Desde la ficha, sin cuenta (RULE-010)");
  await p.waitForTimeout(700); await r.getByRole("button", { name: "Añadir al carrito" }).click();
  return r;
}
const T = [0.5, 9, 24, 34, 44, 54];
async function legacy() {
  const c = await abrir(); const p = await c.newPage(); const a = reloj();
  await p.goto(L + "/"); await quieto(p); await p.goto(fichaL(2)); await quieto(p); await a(3);
  for (const t of ["€ 145.00", "€ 56.50", "€ 63.08"]) await expect(p.getByText(t).first()).toBeVisible();
  await rotulo(p, "Legacy", "Ficha del libro 2: € 63.08", "El descuento del 56,5 % sale como «€ 56.50» y no se muestra el ahorro");
  await a(T[1]); for (const [i, n] of [[1, 2], [2, 1], [11, 2]]) await anadirL(p, i, n);
  await carritoL(p); await a(T[2]);
  for (const t of ["€ 53.34", "€ 110.31", "€ 226.72"]) await expect(p.getByText(t).first()).toBeVisible();
  await rotulo(p, "Legacy", "Libro 11 × 2 = € 110.31 · total € 226.72", "Las líneas suman 226,73: multiplica el precio sin redondear");
  await a(T[3]); await anadirL(p, 2, -3); await carritoL(p); await expect(p.getByText("-3", { exact: true }).first()).toBeVisible();
  await p.getByText("-3", { exact: true }).first().scrollIntoViewIfNeeded();
  await rotulo(p, "Legacy", "Acepta la cantidad −3", "Crea otra línea con importe negativo (defecto de RULE-009)");
  await a(T[4]); const d = (await c.cookies()).filter((k) => k.expires > 0); const v1 = p.video(); await c.close(); await v1.saveAs(SALIDA + "/L1.webm");
  const c2 = await abrir(); await c2.addCookies(d); const q = await c2.newPage(); const a2 = reloj(); await q.goto(L + "/"); await quieto(q); await a2(2.5);
  await expect(q.getByText("My Cart")).toHaveCount(0); await rotulo(q, "Legacy", "Navegador cerrado y abierto: el carrito se ha perdido", "Vivía en la memoria de la sesión (RULE-022)");
  await a2(10); const v2 = q.video(); await c2.close(); await v2.saveAs(SALIDA + "/L2.webm");
}
async function nueva() {
  const c = await abrir(); const p = await c.newPage(); const a = reloj();
  await p.goto(`${N}/libros/2`); await quieto(p); await a(3);
  const r = p.getByRole("region", { name: "Precio" }); for (const t of ["63,08 €", "145,00 €", "56,5 %", "81,92 €"]) await expect(r).toContainText(t);
  await rotulo(p, "Nueva", "Ficha del libro 2: 63,08 €", "Mismo precio (RULE-001); descuento en %, y «Ahorras 81,92 €» (RULE-002)");
  await a(T[1]); for (const [i, n] of [[1, 2], [2, 1], [11, 2]]) { const x = await anadirN(p, i, n); await expect(x.getByRole("status")).toContainText("Añadido"); await p.waitForTimeout(900); }
  await p.goto(N + "/carrito"); await expect(p.getByTestId("total-carrito")).toContainText("226,72 €"); await expect(p.getByText("110,30 €")).toBeVisible(); await a(T[2]);
  await rotulo(p, "Nueva", "Libro 11 × 2 = 110,30 € · total 226,72 €", "Las líneas suman exactamente el total (cambio intencionado, D06)");
  await a(T[3]); const x = await anadirN(p, 2, -3); await p.waitForTimeout(800);
  const texto = await x.textContent(); if (!/1 (a|y) 99/.test(texto)) throw new Error("sin error de cantidad: " + texto);
  await rotulo(p, "Nueva", "Rechaza la cantidad −3", "Solo de 1 a 99, también en el servidor (cambio intencionado, RULE-009)");
  await a(T[4]); const d = (await c.cookies()).filter((k) => k.expires > 0); const v1 = p.video(); await c.close(); await v1.saveAs(SALIDA + "/N1.webm");
  const c2 = await abrir(); await c2.addCookies(d); const q = await c2.newPage(); const a2 = reloj(); await q.goto(N + "/carrito"); await expect(q.getByTestId("total-carrito")).toContainText("226,72 €"); await a2(2.5);
  await rotulo(q, "Nueva", "Navegador cerrado y abierto: el carrito sigue ahí", "Guardado en PostgreSQL durante 30 días (cambio intencionado, RULE-022)");
  await a2(10); const v2 = q.video(); await c2.close(); await v2.saveAs(SALIDA + "/N2.webm");
}
try { await legacy(); await nueva(); console.log("hecho"); } finally { await b.close(); }
