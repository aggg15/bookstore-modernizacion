import { act, cleanup, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, test, vi } from "vitest";
import { ParticipacionLibro } from "./ParticipacionLibro";

const obtener = vi.hoisted(() => vi.fn());
vi.mock("@/lib/sesion", async (original) => ({
  ...(await original<typeof import("@/lib/sesion")>()),
  obtenerSesion: obtener,
}));
vi.mock("next/navigation", () => ({ useRouter: () => ({ refresh: vi.fn() }) }));

afterEach(() => {
  cleanup();
  obtener.mockReset();
});

describe("ParticipacionLibro (002 FR-016)", () => {
  test("RULE-010 un visitante ve la invitación a iniciar sesión, que vuelve a la ficha", async () => {
    obtener.mockResolvedValue({ usuario: null });
    await act(async () => render(<ParticipacionLibro libroId={4} />));
    expect(screen.getByRole("link", { name: "Inicia sesión para comentar o valorar" })).toHaveAttribute(
      "href",
      "/iniciar-sesion?volver=%2Flibros%2F4",
    );
    expect(screen.queryByLabelText("Tu comentario")).not.toBeInTheDocument();
  });

  test("con sesión muestra los dos formularios", async () => {
    obtener.mockResolvedValue({ usuario: "cliente1" });
    await act(async () => render(<ParticipacionLibro libroId={4} />));
    expect(screen.getByLabelText("Tu comentario")).toBeInTheDocument();
    expect(screen.getByRole("group", { name: "Tu valoración" })).toBeInTheDocument();
  });

  test("si la sesión no se puede consultar, no muestra nada", async () => {
    obtener.mockRejectedValue(new Error("sin API"));
    const { container } = await act(async () => render(<ParticipacionLibro libroId={4} />));
    expect(container).toBeEmptyDOMElement();
  });
});
