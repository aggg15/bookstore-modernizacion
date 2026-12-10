import { describe, expect, test } from "vitest";
import { paginaDeLaUrl, textoDeLaUrl } from "./paginacion";

describe("paginación en la dirección", () => {
  test("la página 1 de la dirección es la 0 de la API", () => {
    expect(paginaDeLaUrl("1")).toBe(0);
    expect(paginaDeLaUrl("3")).toBe(2);
  });

  test("sin página o con valores no válidos se usa la primera", () => {
    for (const v of [undefined, "", "0", "-2", "abc", "1.5"]) expect(paginaDeLaUrl(v)).toBe(0);
    expect(paginaDeLaUrl(["2", "5"])).toBe(1);
  });

  test("toma el primer valor del texto buscado", () => {
    expect(textoDeLaUrl(undefined)).toBe("");
    expect(textoDeLaUrl(["a", "b"])).toBe("a");
  });
});
