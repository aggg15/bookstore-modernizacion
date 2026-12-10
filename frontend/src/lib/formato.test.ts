import { describe, expect, test } from "vitest";
import { formatearImporte, formatearPorcentaje } from "./formato";

const nbsp = " ";

describe("formato de importes", () => {
  test("RULE-026 importe con dos decimales, coma decimal y euro detrás", () => {
    expect(formatearImporte("26.67")).toBe(`26,67${nbsp}€`);
    expect(formatearImporte("63.08")).toBe(`63,08${nbsp}€`);
    expect(formatearImporte("30.00")).toBe(`30,00${nbsp}€`);
  });

  test("RULE-026 separador de miles también con cuatro cifras", () => {
    expect(formatearImporte("1234.50")).toBe(`1.234,50${nbsp}€`);
  });

  test("RULE-026 el descuento se muestra como porcentaje, no como moneda", () => {
    expect(formatearPorcentaje("11.10")).toBe(`11,1${nbsp}%`);
    expect(formatearPorcentaje("56.50")).toBe(`56,5${nbsp}%`);
    expect(formatearPorcentaje("1.25")).toBe(`1,25${nbsp}%`);
    expect(formatearPorcentaje("0.00")).toBe(`0${nbsp}%`);
  });

  test("rechaza valores que no son decimales", () => {
    expect(() => formatearImporte("26,67")).toThrow();
    expect(() => formatearImporte("abc")).toThrow();
  });
});
