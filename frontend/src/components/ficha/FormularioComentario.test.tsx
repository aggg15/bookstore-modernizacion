import { act, cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, test, vi } from "vitest";
import { ErrorApi } from "@/lib/api";
import { FormularioComentario } from "./FormularioComentario";

const publicar = vi.hoisted(() => vi.fn());
vi.mock("@/lib/ficha", async (original) => ({
  ...(await original<typeof import("@/lib/ficha")>()),
  publicarComentario: publicar,
}));
const router = vi.hoisted(() => ({ refresh: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

afterEach(() => {
  cleanup();
  publicar.mockReset();
  router.refresh.mockReset();
});

function pintar() {
  render(<FormularioComentario libroId={4} />);
  return {
    texto: screen.getByLabelText("Tu comentario"),
    boton: screen.getByRole("button", { name: "Publicar comentario" }),
  };
}

describe("FormularioComentario (002 FR-017, RULE-012)", () => {
  test("campo con etiqueta, obligatorio y de hasta 10.000 caracteres", () => {
    const { texto } = pintar();
    expect(texto).toBeRequired();
    expect(texto).toHaveAttribute("maxlength", "10000");
  });

  test("RULE-012 publica el texto, lo confirma con role=status y recarga la ficha", async () => {
    publicar.mockResolvedValue({ id: 99, texto: "Muy útil", creadoEn: "2026-12-10T10:00:00Z" });
    const { texto, boton } = pintar();
    fireEvent.change(texto, { target: { value: "Muy útil" } });
    await act(async () => fireEvent.click(boton));
    expect(publicar).toHaveBeenCalledWith(4, "Muy útil");
    expect(screen.getByRole("status")).toHaveTextContent("Comentario publicado");
    expect(texto).toHaveValue("");
    expect(router.refresh).toHaveBeenCalled();
  });

  test("RULE-012 un comentario solo con espacios no se envía y se avisa junto al campo", async () => {
    const { texto, boton } = pintar();
    fireEvent.change(texto, { target: { value: "   " } });
    await act(async () => fireEvent.click(boton));
    expect(publicar).not.toHaveBeenCalled();
    expect(screen.getByRole("alert")).toHaveTextContent("Escribe un comentario");
    expect(texto).toHaveAttribute("aria-invalid", "true");
  });

  test("RULE-010 sin sesión (401) el error se anuncia y el texto se conserva", async () => {
    publicar.mockRejectedValue(new ErrorApi(401, { title: "Inicia sesión para continuar", status: 401 }));
    const { texto, boton } = pintar();
    fireEvent.change(texto, { target: { value: "Muy útil" } });
    await act(async () => fireEvent.click(boton));
    expect(screen.getByRole("alert")).toHaveTextContent("Inicia sesión para continuar");
    expect(texto).toHaveValue("Muy útil");
  });
});
