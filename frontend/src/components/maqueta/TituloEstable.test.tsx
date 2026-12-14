import { cleanup, render } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, test } from "vitest";
import { TituloEstable } from "./TituloEstable";

/** Deja que corra el MutationObserver (microtarea) antes de mirar el documento. */
const microtareas = () => new Promise<void>((r) => setTimeout(r, 0));

function ponerTitulo(texto: string) {
  const t = document.createElement("title");
  t.textContent = texto;
  document.head.appendChild(t);
  return t;
}

beforeEach(() => {
  document.head.innerHTML = "";
});
afterEach(cleanup);

describe("TituloEstable (WCAG 2.4.2, #34)", () => {
  test("si la transición quita el <title>, el documento conserva el último título", async () => {
    const viejo = ponerTitulo("Libro A · BookStore");
    render(<TituloEstable />);
    viejo.remove();
    await microtareas();
    expect(document.title).toBe("Libro A · BookStore");
  });

  test("cuando llega el <title> nuevo, se quita el provisional y manda el nuevo", async () => {
    const viejo = ponerTitulo("Libro A · BookStore");
    render(<TituloEstable />);
    viejo.remove();
    await microtareas();
    ponerTitulo("Libro B · BookStore");
    await microtareas();
    expect(document.title).toBe("Libro B · BookStore");
    expect(document.head.querySelectorAll("title")).toHaveLength(1);
  });

  test("con el <title> en su sitio no añade nada", async () => {
    ponerTitulo("Libro A · BookStore");
    render(<TituloEstable />);
    const nuevo = ponerTitulo("Libro B · BookStore");
    document.head.querySelector("title")!.remove();
    await microtareas();
    expect(document.head.querySelectorAll("title")).toHaveLength(1);
    expect(document.head.querySelector("title")).toBe(nuevo);
  });
});
