import { afterEach, describe, expect, test, vi } from "vitest";
import { anadirAlCarrito, cambiarCantidad, type Carrito, decrementar, EVENTO_CARRITO, incrementar, obtenerCarrito, quitar, textoDeError } from "./carrito";
import { ErrorApi } from "./api";

const carrito: Carrito = {
  lineas: [],
  unidades: 0,
  total: "0.00",
  moneda: "EUR",
  limites: { cantidadMaxima: 99, lineasMaximas: 50 },
};

function simularFetch() {
  const f = vi.fn().mockImplementation(async () => new Response(JSON.stringify(carrito), { status: 200 }));
  vi.stubGlobal("fetch", f);
  return f;
}

afterEach(() => vi.unstubAllGlobals());

function conTokenCsrf(hay: boolean) {
  document.cookie = hay ? "XSRF-TOKEN=abc; path=/" : "XSRF-TOKEN=; path=/; expires=Thu, 01 Jan 1970 00:00:00 GMT";
}

describe("lib/carrito", () => {
  test.each([
    ["añadir", () => anadirAlCarrito(1, 2), "/api/carrito/lineas", "POST", { libroId: 1, cantidad: 2 }],
    ["incrementar", () => incrementar(7), "/api/carrito/lineas/7/incremento", "POST", undefined],
    ["decrementar", () => decrementar(7), "/api/carrito/lineas/7/decremento", "POST", undefined],
    ["cambiar cantidad", () => cambiarCantidad(7, 5), "/api/carrito/lineas/7/cantidad", "PUT", { cantidad: 5 }],
    ["quitar", () => quitar(7), "/api/carrito/lineas/7", "DELETE", undefined],
  ])("%s llama a la operación del contrato y emite carrito-cambiado", async (_n, operar, url, metodo, cuerpo) => {
    conTokenCsrf(true);
    const f = simularFetch();
    const oyente = vi.fn();
    window.addEventListener(EVENTO_CARRITO, oyente);
    await operar();
    window.removeEventListener(EVENTO_CARRITO, oyente);
    const [u, op] = f.mock.calls[0];
    expect(u).toBe(url);
    expect(op.method).toBe(metodo);
    expect(op.body ? JSON.parse(op.body) : undefined).toEqual(cuerpo);
    expect(oyente).toHaveBeenCalledOnce();
    expect((oyente.mock.calls[0][0] as CustomEvent<Carrito>).detail).toEqual(carrito);
  });

  test("sin la cookie XSRF-TOKEN, añadir pide antes el carrito para obtenerla", async () => {
    conTokenCsrf(false);
    const f = simularFetch();
    await anadirAlCarrito(1, 1);
    expect(f.mock.calls.map((c) => [c[0], c[1].method])).toEqual([
      ["/api/carrito", "GET"],
      ["/api/carrito/lineas", "POST"],
    ]);
  });

  test("obtener el carrito no emite el evento de cambio", async () => {
    const f = simularFetch();
    const oyente = vi.fn();
    window.addEventListener(EVENTO_CARRITO, oyente);
    await obtenerCarrito();
    window.removeEventListener(EVENTO_CARRITO, oyente);
    expect(f.mock.calls[0][0]).toBe("/api/carrito");
    expect(oyente).not.toHaveBeenCalled();
  });

  test("el texto de error usa title y detail del problema", () => {
    expect(textoDeError(new ErrorApi(409, { title: "Cantidad máxima alcanzada", detail: "Como mucho 99." }))).toBe(
      "Cantidad máxima alcanzada. Como mucho 99.",
    );
    expect(
      textoDeError(
        new ErrorApi(400, { title: "Parámetros no válidos", errores: [{ campo: "cantidad", mensaje: "Debe ser un número entero entre 1 y 99." }] }),
      ),
    ).toBe("Parámetros no válidos. Debe ser un número entero entre 1 y 99.");
    expect(textoDeError(new TypeError("fetch failed"))).toBe("No se ha podido conectar con la tienda.");
  });

  test("RULE-009 una cantidad no válida dice qué corregir, sin el detalle técnico ni dos puntos seguidos", () => {
    // Forma real de la respuesta del backend (ManejadorErrores.noValidos) para la cantidad −3.
    const problema = {
      title: "Parámetros no válidos",
      detail: "Revisa los parámetros indicados en «errores».",
      errores: [{ campo: "cantidad", mensaje: "Debe ser un número entero entre 1 y 99." }],
    };
    expect(textoDeError(new ErrorApi(400, problema))).toBe("Parámetros no válidos. Debe ser un número entero entre 1 y 99.");
    expect(textoDeError(new ErrorApi(409, { title: "Sin stock.", detail: "Prueba más tarde." }))).toBe(
      "Sin stock. Prueba más tarde.",
    );
  });
});
