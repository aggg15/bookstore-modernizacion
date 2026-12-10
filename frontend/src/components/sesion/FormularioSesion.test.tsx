import { act, cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, describe, expect, test, vi } from "vitest";
import { ErrorApi } from "@/lib/api";
import type { ResultadoSesion } from "@/lib/sesion";
import { FormularioSesion } from "./FormularioSesion";

const iniciar = vi.hoisted(() => vi.fn());
const guardar = vi.hoisted(() => vi.fn());
vi.mock("@/lib/sesion", async (original) => ({
  ...(await original<typeof import("@/lib/sesion")>()),
  iniciarSesion: iniciar,
  guardarAvisos: guardar,
}));
const router = vi.hoisted(() => ({ push: vi.fn(), refresh: vi.fn() }));
vi.mock("next/navigation", () => ({ useRouter: () => router }));

const resultado: ResultadoSesion = {
  usuario: "cliente1",
  carrito: { lineas: [], unidades: 0, total: "0.00", moneda: "EUR", limites: { cantidadMaxima: 99, lineasMaximas: 50 } },
  avisos: ["Del libro «X» solo caben 99 unidades: no se han pasado 3."],
};

afterEach(() => {
  cleanup();
  iniciar.mockReset();
  guardar.mockReset();
  router.push.mockReset();
  router.refresh.mockReset();
});

function pintar(volver?: string) {
  render(<FormularioSesion volver={volver} />);
  const usuario = screen.getByLabelText("Usuario");
  const contrasena = screen.getByLabelText("Contraseña");
  fireEvent.change(usuario, { target: { value: "cliente1" } });
  fireEvent.change(contrasena, { target: { value: "secreta" } });
  return { usuario, contrasena, boton: screen.getByRole("button", { name: "Iniciar sesión" }) };
}

describe("FormularioSesion (004 FR-005, FR-013)", () => {
  test("campos con etiqueta y autocompletado", () => {
    const { usuario, contrasena } = pintar();
    expect(usuario).toHaveAttribute("autocomplete", "username");
    expect(contrasena).toHaveAttribute("type", "password");
    expect(contrasena).toHaveAttribute("autocomplete", "current-password");
    expect(usuario).toBeRequired();
  });

  test("RULE-019 el botón se desactiva mientras espera: no hay doble inicio de sesión", async () => {
    let resolver!: (r: ResultadoSesion) => void;
    iniciar.mockReturnValue(new Promise<ResultadoSesion>((r) => (resolver = r)));
    const { boton } = pintar();
    fireEvent.click(boton);
    expect(boton).toBeDisabled();
    fireEvent.click(boton);
    expect(iniciar).toHaveBeenCalledOnce();
    expect(iniciar).toHaveBeenCalledWith("cliente1", "secreta");
    await act(async () => resolver(resultado));
  });

  test("FR-005 FR-007 al iniciar sesión guarda los avisos y vuelve a la página de origen", async () => {
    iniciar.mockResolvedValue(resultado);
    const { boton } = pintar("/libros/1");
    await act(async () => fireEvent.click(boton));
    expect(guardar).toHaveBeenCalledWith(resultado.avisos);
    expect(router.push).toHaveBeenCalledWith("/libros/1");
  });

  test("FR-005 una dirección de vuelta de otro sitio lleva a la portada", async () => {
    iniciar.mockResolvedValue(resultado);
    const { boton } = pintar("https://otro.example/");
    await act(async () => fireEvent.click(boton));
    expect(router.push).toHaveBeenCalledWith("/");
  });

  test("FR-013 el error se anuncia con role=alert, sin detalles internos, y se puede reintentar", async () => {
    iniciar.mockRejectedValue(new ErrorApi(401, { title: "Usuario o contraseña incorrectos", status: 401 }));
    const { boton, contrasena } = pintar();
    await act(async () => fireEvent.click(boton));
    expect(screen.getByRole("alert")).toHaveTextContent("Usuario o contraseña incorrectos");
    expect(boton).toBeEnabled();
    expect(contrasena).toHaveValue("");
    expect(router.push).not.toHaveBeenCalled();
  });
});
