import { act, cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, test, vi } from "vitest";
import { ErrorApi } from "@/lib/api";
import type { Carrito } from "@/lib/carrito";
import { AnadirAlCarrito } from "./AnadirAlCarrito";

const anadir = vi.hoisted(() => vi.fn());
vi.mock("@/lib/carrito", async (original) => ({
  ...(await original<typeof import("@/lib/carrito")>()),
  anadirAlCarrito: anadir,
}));

const carrito: Carrito = {
  lineas: [],
  unidades: 2,
  total: "53.34",
  moneda: "EUR",
  limites: { cantidadMaxima: 99, lineasMaximas: 50 },
};

afterEach(() => {
  cleanup();
  anadir.mockReset();
});

function pintar() {
  render(<AnadirAlCarrito libroId={1} titulo="Materials" />);
  return {
    campo: screen.getByRole("spinbutton", { name: "Cantidad" }),
    boton: screen.getByRole("button", { name: "Añadir al carrito" }),
  };
}

describe("AnadirAlCarrito (FR-001)", () => {
  test("el campo de cantidad empieza en 1 y admite de 1 a 99", () => {
    const { campo } = pintar();
    expect(campo).toHaveValue(1);
    expect(campo).toHaveAttribute("min", "1");
    expect(campo).toHaveAttribute("max", "99");
  });

  test("RULE-019 el botón se desactiva mientras espera: no hay doble alta", async () => {
    let resolver!: (c: Carrito) => void;
    anadir.mockReturnValue(new Promise<Carrito>((r) => (resolver = r)));
    const { campo, boton } = pintar();
    fireEvent.change(campo, { target: { value: "2" } });
    fireEvent.click(boton);
    expect(boton).toBeDisabled();
    fireEvent.click(boton);
    expect(anadir).toHaveBeenCalledOnce();
    expect(anadir).toHaveBeenCalledWith(1, 2);
    await act(async () => resolver(carrito));
    expect(boton).toBeEnabled();
  });

  test("la confirmación tiene role=status y enlaza a «Mi carrito»", async () => {
    anadir.mockResolvedValue(carrito);
    const { campo, boton } = pintar();
    fireEvent.change(campo, { target: { value: "2" } });
    await act(async () => fireEvent.click(boton));
    const estado = screen.getByRole("status");
    expect(estado).toHaveTextContent("Añadido: 2 × Materials");
    expect(screen.getByRole("link", { name: "Ver mi carrito" })).toHaveAttribute("href", "/carrito");
  });

  test.each([
    [409, "Cantidad máxima alcanzada"],
    [400, "Parámetros no válidos"],
  ])("RULE-009 un %i muestra el title del problema", async (status, title) => {
    anadir.mockRejectedValue(new ErrorApi(status, { status, title }));
    const { boton } = pintar();
    await act(async () => fireEvent.click(boton));
    expect(screen.getByRole("alert")).toHaveTextContent(title);
    expect(screen.queryByRole("status")).not.toBeInTheDocument();
  });

  test("RULE-009 envía lo escrito aunque no sea válido: valida el servidor", async () => {
    anadir.mockRejectedValue(
      new ErrorApi(400, {
        title: "Parámetros no válidos",
        errores: [{ campo: "cantidad", mensaje: "Debe ser un número entero entre 1 y 99." }],
      }),
    );
    const { campo, boton } = pintar();
    fireEvent.change(campo, { target: { value: "0" } });
    await act(async () => fireEvent.click(boton));
    expect(anadir).toHaveBeenCalledWith(1, 0);
    expect(screen.getByRole("alert")).toHaveTextContent("Debe ser un número entero entre 1 y 99.");
    expect(campo).toHaveAttribute("aria-invalid", "true");
  });
});
