import { act, cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, test, vi } from "vitest";
import { ErrorApi } from "@/lib/api";
import { FormularioValoracion } from "./FormularioValoracion";

const valorar = vi.hoisted(() => vi.fn());
vi.mock("@/lib/ficha", async (original) => ({
  ...(await original<typeof import("@/lib/ficha")>()),
  valorarLibro: valorar,
}));
const router = vi.hoisted(() => ({ refresh: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

afterEach(() => {
  cleanup();
  valorar.mockReset();
  router.refresh.mockReset();
});

describe("FormularioValoracion (002 FR-019, FR-020)", () => {
  test("RULE-011 solo ofrece valores enteros de 1 a 5", () => {
    render(<FormularioValoracion libroId={4} />);
    const opciones = screen.getAllByRole("radio");
    expect(opciones.map((o) => (o as HTMLInputElement).value)).toEqual(["1", "2", "3", "4", "5"]);
    expect(screen.getByRole("group", { name: "Tu valoración" })).toBeInTheDocument();
  });

  test("RULE-006 envía el voto y anuncia la media nueva", async () => {
    valorar.mockResolvedValue({ media: "2.5", votos: 2 });
    render(<FormularioValoracion libroId={4} />);
    fireEvent.click(screen.getByRole("radio", { name: "1" }));
    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Valorar" })));
    expect(valorar).toHaveBeenCalledWith(4, 1);
    expect(screen.getByRole("status")).toHaveTextContent("Valoración guardada: media 2,5 de 5 con 2 votos");
    expect(router.refresh).toHaveBeenCalled();
  });

  test("sin elegir un valor no se envía y se avisa", async () => {
    render(<FormularioValoracion libroId={4} />);
    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Valorar" })));
    expect(valorar).not.toHaveBeenCalled();
    expect(screen.getByRole("alert")).toHaveTextContent("Elige una valoración");
  });

  test("RULE-010 el error del servidor se anuncia con role=alert", async () => {
    valorar.mockRejectedValue(new ErrorApi(401, { title: "Inicia sesión para continuar", status: 401 }));
    render(<FormularioValoracion libroId={4} />);
    fireEvent.click(screen.getByRole("radio", { name: "4" }));
    await act(async () => fireEvent.click(screen.getByRole("button", { name: "Valorar" })));
    expect(screen.getByRole("alert")).toHaveTextContent("Inicia sesión para continuar");
  });
});
