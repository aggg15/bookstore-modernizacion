import { describe, expect, test } from "vitest";
import { ErrorApi } from "@/lib/api";
import * as cat from "./catalogo-simulado";

// Los valores esperados son los del quickstart de 001 (datos del legacy).
describe("catálogo simulado según el contrato de 001", () => {
  test("RULE-031 árbol de dos niveles en orden alfabético", async () => {
    const arbol = await cat.listarCategorias();
    expect(arbol.map((c) => c.nombre)).toEqual(["Arts & Entertainment", "Business & Technology", "Fiction", "Nonfiction"]);
    expect(arbol[0].subcategorias.map((s) => s.nombre)).toEqual(["Architecture", "Art", "Graphic Design"]);
  });

  test("RULE-030 libros de «Art» por título, 20 por página", async () => {
    const p = await cat.listarLibrosDeCategoria(9, 0);
    expect(p.totalElementos).toBe(6);
    expect(p.tamano).toBe(20);
    expect(p.elementos[0]).toMatchObject({ titulo: "Collage Unleashed", precioVenta: "25.22", moneda: "EUR" });
  });

  test("RULE-007 una raíz incluye los libros de sus subcategorías", async () => {
    expect((await cat.listarLibrosDeCategoria(1, 0)).totalElementos).toBe(18);
  });

  test("relacionadas dirigidas y en orden alfabético (FR-006)", async () => {
    expect((await cat.obtenerCategoria(9)).relacionadas.map((c) => c.nombre)).toEqual(["Architecture", "Graphic Design", "History"]);
    expect((await cat.obtenerCategoria(1)).relacionadas).toEqual([]);
  });

  test("RULE-028 seis destacados por título", async () => {
    const d = await cat.listarDestacados();
    expect(d).toHaveLength(6);
    expect(d[0].titulo).toBe("Agile Web Development with Rails : A Pragmatic Guide");
  });

  test("RULE-027 búsqueda por título, ISBN y autor, sin distinguir mayúsculas", async () => {
    expect((await cat.buscarLibros("CARAVAGGIO", 0)).elementos.map((l) => l.titulo)).toEqual([
      "The Lost Painting: The Quest for a Caravaggio Masterpiece",
    ]);
    expect((await cat.buscarLibros("0471", 0)).totalElementos).toBe(1);
    expect((await cat.buscarLibros("mcmorrough", 0)).elementos[0].precioVenta).toBe("26.67");
  });

  test("RULE-027 % y _ son literales y la búsqueda vacía devuelve todo", async () => {
    expect((await cat.buscarLibros("%", 0)).totalElementos).toBe(0);
    const todo = await cat.buscarLibros("   ", 0);
    expect([todo.totalElementos, todo.totalPaginas]).toEqual([60, 6]);
  });

  test("categoría inexistente → 404; página negativa → 400", async () => {
    await expect(cat.obtenerCategoria(99)).rejects.toMatchObject({ status: 404 });
    await expect(cat.listarLibrosDeCategoria(9, -1)).rejects.toBeInstanceOf(ErrorApi);
  });
});
