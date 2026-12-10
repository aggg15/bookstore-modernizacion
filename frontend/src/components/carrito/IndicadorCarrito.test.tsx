import { act, cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, test, vi } from "vitest";
import { type Carrito, EVENTO_CARRITO } from "@/lib/carrito";
import { IndicadorCarrito } from "./IndicadorCarrito";

const obtener = vi.hoisted(() => vi.fn());
vi.mock("@/lib/carrito", async (original) => ({
  ...(await original<typeof import("@/lib/carrito")>()),
  obtenerCarrito: obtener,
}));

/** El indicador es un elemento de la lista de la navegación. */
function pintar() {
  return render(<IndicadorCarrito />, { wrapper: ({ children }) => <ul>{children}</ul> });
}

function conUnidades(unidades: number): Carrito {
  return { lineas: [], unidades, total: "0.00", moneda: "EUR", limites: { cantidadMaxima: 99, lineasMaximas: 50 } };
}

afterEach(() => {
  cleanup();
  obtener.mockReset();
});

describe("IndicadorCarrito (003 FR-017)", () => {
  test("RULE-029 sin unidades no se muestra", async () => {
    obtener.mockResolvedValue(conUnidades(0));
    await act(async () => pintar());
    expect(screen.queryByRole("link")).not.toBeInTheDocument();
  });

  test("RULE-029 con unidades enlaza a /carrito con el número", async () => {
    obtener.mockResolvedValue(conUnidades(3));
    await act(async () => pintar());
    const enlace = screen.getByRole("link", { name: "Mi carrito, 3 artículos" });
    expect(enlace).toHaveTextContent("Mi carrito (3)");
    expect(enlace).toHaveAttribute("href", "/carrito");
  });

  test("con 1 unidad dice «1 artículo»", async () => {
    obtener.mockResolvedValue(conUnidades(1));
    await act(async () => pintar());
    expect(screen.getByRole("link", { name: "Mi carrito, 1 artículo" })).toBeInTheDocument();
  });

  test("se actualiza con el evento carrito-cambiado sin volver a pedir el carrito", async () => {
    obtener.mockResolvedValue(conUnidades(0));
    await act(async () => pintar());
    await act(async () => {
      window.dispatchEvent(new CustomEvent(EVENTO_CARRITO, { detail: conUnidades(5) }));
    });
    expect(screen.getByRole("link", { name: "Mi carrito, 5 artículos" })).toBeInTheDocument();
    expect(obtener).toHaveBeenCalledOnce();
  });

  test("si la petición falla no muestra nada ni lanza error (doble de la API de #22)", async () => {
    obtener.mockRejectedValue(new Error("404"));
    await act(async () => pintar());
    expect(screen.queryByRole("link")).not.toBeInTheDocument();
  });
});
