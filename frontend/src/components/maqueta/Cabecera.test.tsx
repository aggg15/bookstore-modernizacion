import { render, screen } from "@testing-library/react";
import { describe, expect, test, vi } from "vitest";
import { Cabecera } from "./Cabecera";

// El indicador del carrito se prueba aparte (IndicadorCarrito.test.tsx): aquí no pide nada.
vi.mock("@/components/carrito/IndicadorCarrito", () => ({ IndicadorCarrito: () => <li>indicador</li> }));
vi.mock("@/components/sesion/EstadoSesion", () => ({ EstadoSesion: () => <li>sesión</li> }));

describe("Cabecera", () => {
  test("tiene una navegación principal etiquetada con sus enlaces y el indicador del carrito", () => {
    render(<Cabecera />);
    const nav = screen.getByRole("navigation", { name: "Principal" });
    expect(nav).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Inicio" })).toHaveAttribute("href", "/");
    expect(screen.getByRole("link", { name: "Buscar" })).toHaveAttribute("href", "/buscar");
    // RULE-029: ya no hay un enlace fijo «Mi carrito»; lo pone el indicador cuando hay líneas.
    expect(screen.queryByRole("link", { name: "Mi carrito" })).not.toBeInTheDocument();
    expect(nav).toHaveTextContent("indicador");
  });
});
