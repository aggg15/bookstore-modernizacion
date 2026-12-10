import { expect, test } from "vitest";
import { formatearFecha } from "./fecha";

test("fecha larga en español y en la zona Europe/Madrid", () => {
  expect(formatearFecha("2026-12-01T10:00:00Z")).toBe("1 de diciembre de 2026");
  // 23:30 UTC del 31 de diciembre ya es 1 de enero en Madrid.
  expect(formatearFecha("2026-12-31T23:30:00Z")).toBe("1 de enero de 2027");
});
