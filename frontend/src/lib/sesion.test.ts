import { afterEach, describe, expect, test, vi } from "vitest";
import { type Carrito, EVENTO_CARRITO } from "./carrito";
import { cerrarSesion, destinoSeguro, EVENTO_SESION, guardarAvisos, iniciarSesion, obtenerSesion, tomarAvisos } from "./sesion";

const carrito: Carrito = {
  lineas: [],
  unidades: 3,
  total: "116.42",
  moneda: "EUR",
  limites: { cantidadMaxima: 99, lineasMaximas: 50 },
};

function simularFetch(cuerpo: unknown, status = 200) {
  const f = vi.fn().mockImplementation(() =>
    Promise.resolve(status === 204 ? new Response(null, { status }) : new Response(JSON.stringify(cuerpo), { status })),
  );
  vi.stubGlobal("fetch", f);
  return f;
}

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = "XSRF-TOKEN=; max-age=0";
  sessionStorage.clear();
});

describe("lib/sesion (004, contracts/sesion.openapi.yaml)", () => {
  test("obtenerSesion pide GET /api/sesion sin caché", async () => {
    const f = simularFetch({ usuario: null });
    expect(await obtenerSesion()).toEqual({ usuario: null });
    expect(f.mock.calls[0][0]).toBe("/api/sesion");
    expect(f.mock.calls[0][1].cache).toBe("no-store");
  });

  test("RULE-019 iniciarSesion envía las credenciales con CSRF y emite el carrito combinado", async () => {
    document.cookie = "XSRF-TOKEN=abc";
    const f = simularFetch({ usuario: "cliente1", carrito, avisos: [] });
    const carritoCambiado = vi.fn();
    const sesionCambiada = vi.fn();
    window.addEventListener(EVENTO_CARRITO, carritoCambiado);
    window.addEventListener(EVENTO_SESION, sesionCambiada);
    const r = await iniciarSesion("cliente1", "secreta");
    window.removeEventListener(EVENTO_CARRITO, carritoCambiado);
    window.removeEventListener(EVENTO_SESION, sesionCambiada);

    expect(r.usuario).toBe("cliente1");
    const [url, op] = f.mock.calls[0];
    expect(url).toBe("/api/sesion");
    expect(op.method).toBe("POST");
    expect(JSON.parse(op.body)).toEqual({ usuario: "cliente1", contrasena: "secreta" });
    expect(new Headers(op.headers).get("X-XSRF-TOKEN")).toBe("abc");
    expect((carritoCambiado.mock.calls[0][0] as CustomEvent<Carrito>).detail).toEqual(carrito);
    expect(sesionCambiada).toHaveBeenCalledOnce();
  });

  test("sin cookie XSRF-TOKEN, la pide antes con GET /api/sesion", async () => {
    const f = simularFetch({ usuario: "cliente1", carrito, avisos: [] });
    await iniciarSesion("cliente1", "secreta");
    expect(f.mock.calls.map((c) => c[1].method)).toEqual(["GET", "POST"]);
  });

  test("RULE-022 cerrarSesion llama a DELETE y deja el carrito vacío", async () => {
    document.cookie = "XSRF-TOKEN=abc";
    const f = simularFetch(null, 204);
    const carritoCambiado = vi.fn();
    window.addEventListener(EVENTO_CARRITO, carritoCambiado);
    await cerrarSesion();
    window.removeEventListener(EVENTO_CARRITO, carritoCambiado);
    expect(f.mock.calls[0][1].method).toBe("DELETE");
    expect((carritoCambiado.mock.calls[0][0] as CustomEvent<Carrito>).detail.unidades).toBe(0);
  });

  test.each([
    ["/libros/1", "/libros/1"],
    ["/carrito?x=1", "/carrito?x=1"],
    [null, "/"],
    ["", "/"],
    ["https://otro.example/", "/"],
    ["//otro.example/", "/"],
    ["/\\otro.example", "/"],
    ["javascript:alert(1)", "/"],
    ["/iniciar-sesion?volver=/carrito", "/"],
    ["/\t/otro.example", "/"],
    ["/\n/otro.example", "/"],
    ["/\r\n/otro.example", "/"],
    ["/buscar?q=arte#r", "/buscar?q=arte#r"],
  ])("FR-005 tras iniciar sesión vuelve solo a páginas de la tienda: %s → %s", (volver, esperado) => {
    expect(destinoSeguro(volver)).toBe(esperado);
  });

  test("FR-007 los avisos se guardan para la página de destino y se leen una sola vez", () => {
    guardarAvisos(["Del libro «X» solo caben 99 unidades: no se han pasado 3."]);
    expect(tomarAvisos()).toEqual(["Del libro «X» solo caben 99 unidades: no se han pasado 3."]);
    expect(tomarAvisos()).toEqual([]);
  });
});
