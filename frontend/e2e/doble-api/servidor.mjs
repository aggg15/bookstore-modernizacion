// Doble de la API del catálogo, SOLO para las pruebas Playwright mientras no existe el backend.
// No forma parte de la aplicación ni de su imagen (.dockerignore excluye e2e/): la interfaz siempre
// llama a la API real por API_URL, y aquí esa URL apunta a este servidor (playwright.config.ts).
//
// Responde el contrato de specs/001-catalogo-navegacion/contracts/catalogo.openapi.yaml con los datos
// de la semilla del legacy (datos-catalogo.json, generado por tools/generar-simulacion-catalogo.py).
// Para el recorrido de «Fallo del servicio» (FR-017), la categoría 500 responde siempre 500.
//
// Uso: node e2e/doble-api/servidor.mjs [puerto]   (por defecto 3101)

import { createServer } from "node:http";
import { readFileSync } from "node:fs";

const datos = JSON.parse(readFileSync(new URL("./datos-catalogo.json", import.meta.url), "utf8"));
const puerto = Number(process.argv[2] ?? process.env.PUERTO ?? 3101);
const CATEGORIA_QUE_FALLA = 500;

/** Orden binario, como COLLATE "C" (R5 de 001). */
const porTexto = (a, b) => (a < b ? -1 : a > b ? 1 : 0);
const ref = (c) => ({ id: c.id, nombre: c.nombre });
const resumen = (l) => ({ id: l.id, titulo: l.titulo, autores: l.autores, precioVenta: l.precioVenta, moneda: "EUR", miniatura: null });
const subcategoriasDe = (id) => datos.categorias.filter((c) => c.padreId === id).map(ref).sort((a, b) => porTexto(a.nombre, b.nombre));
const categoria = (id) => datos.categorias.find((c) => c.id === id);

function paginar(lista, pagina, tamano) {
  return {
    pagina,
    tamano,
    totalElementos: lista.length,
    totalPaginas: Math.ceil(lista.length / tamano),
    elementos: lista.slice(pagina * tamano, (pagina + 1) * tamano).map(resumen),
  };
}

class Problema extends Error {
  constructor(status, cuerpo) {
    super(cuerpo.title);
    this.status = status;
    this.cuerpo = { status, ...cuerpo };
  }
}

const invalido = (campo, mensaje) => new Problema(400, { title: "Parámetros no válidos", errores: [{ campo, mensaje }] });

function leerPagina(url) {
  const v = url.searchParams.get("pagina") ?? "0";
  if (!/^\d+$/.test(v)) throw invalido("pagina", "Debe ser 0 o mayor.");
  return Number(v);
}

function leerId(texto) {
  if (!/^\d+$/.test(texto)) throw invalido("categoriaId", "Debe ser un número.");
  const id = Number(texto);
  if (id === CATEGORIA_QUE_FALLA) throw new Problema(500, { title: "Error interno" });
  const c = categoria(id);
  if (!c) throw new Problema(404, { title: "Categoría no encontrada", detail: `No existe la categoría ${id}.` });
  return c;
}

const rutas = [
  [/^\/api\/catalogo\/categorias$/, () =>
    datos.categorias
      .filter((c) => c.padreId === null)
      .map((c) => ({ ...ref(c), subcategorias: subcategoriasDe(c.id) }))
      .sort((a, b) => porTexto(a.nombre, b.nombre))],
  [/^\/api\/catalogo\/categorias\/([^/]+)$/, (_url, [id]) => {
    const c = leerId(id);
    return {
      ...ref(c),
      padre: c.padreId === null ? null : ref(categoria(c.padreId)),
      subcategorias: subcategoriasDe(c.id),
      relacionadas: datos.relaciones
        .filter(([origen]) => origen === c.id)
        .map(([, destino]) => ref(categoria(destino)))
        .sort((a, b) => porTexto(a.nombre, b.nombre)),
    };
  }],
  [/^\/api\/catalogo\/categorias\/([^/]+)\/libros$/, (url, [id]) => {
    const c = leerId(id);
    const ids = new Set([c.id, ...subcategoriasDe(c.id).map((s) => s.id)]);
    const libros = datos.libros.filter((l) => ids.has(l.categoriaId)).sort((a, b) => porTexto(a.titulo, b.titulo));
    return paginar(libros, leerPagina(url), 20);
  }],
  [/^\/api\/catalogo\/destacados$/, () =>
    datos.libros.filter((l) => l.destacado).sort((a, b) => porTexto(a.titulo, b.titulo)).map(resumen)],
  [/^\/api\/catalogo\/libros$/, (url) => {
    const q = (url.searchParams.get("q") ?? "").trim().toLowerCase();
    if (q.length > 100) throw invalido("q", "Como máximo 100 caracteres.");
    const coincide = (l) =>
      q === "" || l.titulo.toLowerCase().includes(q) || l.isbn.toLowerCase().includes(q) ||
      l.autores.some((a) => a.nombre.toLowerCase().includes(q));
    return paginar(datos.libros.filter(coincide).sort((a, b) => porTexto(a.titulo, b.titulo)), leerPagina(url), 10);
  }],
];

createServer((req, res) => {
  const url = new URL(req.url ?? "/", "http://localhost");
  const enviar = (status, cuerpo, tipo = "application/json") => {
    res.writeHead(status, { "Content-Type": tipo });
    res.end(JSON.stringify(cuerpo));
  };
  if (url.pathname === "/salud") return enviar(200, { estado: "ok" });
  if (req.method !== "GET") return enviar(405, { status: 405, title: "Método no permitido" }, "application/problem+json");
  for (const [patron, manejar] of rutas) {
    const m = url.pathname.match(patron);
    if (!m) continue;
    try {
      return enviar(200, manejar(url, m.slice(1)));
    } catch (e) {
      if (e instanceof Problema) return enviar(e.status, e.cuerpo, "application/problem+json");
      return enviar(500, { status: 500, title: "Error interno" }, "application/problem+json");
    }
  }
  enviar(404, { status: 404, title: "No encontrado" }, "application/problem+json");
}).listen(puerto, () => console.log(`Doble de la API del catálogo en http://localhost:${puerto}`));
