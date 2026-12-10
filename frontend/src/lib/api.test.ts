import { afterEach, describe, expect, test, vi } from "vitest";
import { ErrorApi, pedirApi } from "./api";

afterEach(() => {
  vi.unstubAllGlobals();
  document.cookie = "XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT";
});

describe("cliente de la API", () => {
  test("GET relativo a /api en el navegador y devuelve el JSON", async () => {
    const fetchMock = vi.fn().mockResolvedValue(new Response(JSON.stringify({ id: 1 }), { status: 200 }));
    vi.stubGlobal("fetch", fetchMock);
    await expect(pedirApi<{ id: number }>("/catalogo/libros/1")).resolves.toEqual({ id: 1 });
    expect(fetchMock.mock.calls[0][0]).toBe("/api/catalogo/libros/1");
  });

  test("envía el token CSRF en las escrituras", async () => {
    document.cookie = "XSRF-TOKEN=abc123";
    const fetchMock = vi.fn().mockResolvedValue(new Response(null, { status: 204 }));
    vi.stubGlobal("fetch", fetchMock);
    await pedirApi("/x", { method: "POST", body: "{}" });
    const cabeceras = fetchMock.mock.calls[0][1].headers as Headers;
    expect(cabeceras.get("X-XSRF-TOKEN")).toBe("abc123");
  });

  test("convierte problem+json en ErrorApi", async () => {
    const cuerpo = { title: "No encontrado", status: 404 };
    vi.stubGlobal("fetch", vi.fn().mockResolvedValue(new Response(JSON.stringify(cuerpo), { status: 404 })));
    const error = await pedirApi("/catalogo/libros/999").catch((e) => e);
    expect(error).toBeInstanceOf(ErrorApi);
    expect((error as ErrorApi).noEncontrado).toBe(true);
  });
});
