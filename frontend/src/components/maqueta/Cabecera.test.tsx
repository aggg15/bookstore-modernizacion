import { render, screen } from "@testing-library/react";
import { describe, expect, test } from "vitest";
import { Cabecera } from "./Cabecera";

describe("Cabecera", () => {
  test("tiene una navegación principal etiquetada con sus enlaces", () => {
    render(<Cabecera />);
    const nav = screen.getByRole("navigation", { name: "Principal" });
    expect(nav).toBeInTheDocument();
    expect(screen.getByRole("link", { name: "Mi carrito" })).toHaveAttribute("href", "/carrito");
  });
});
