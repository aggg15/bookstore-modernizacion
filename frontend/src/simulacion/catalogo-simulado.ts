// Implementación simulada del contrato de 001 sobre los datos de la semilla del legacy
// (datos-catalogo.json, generado por tools/generar-simulacion-catalogo.py). Reproduce las reglas
// del contrato: árbol de dos niveles, orden binario como COLLATE "C" (R5 de 001), raíz con los libros
// de sus subcategorías (RULE-007), 20 libros por página en categorías y 10 en la búsqueda (RULE-030),
// búsqueda sin distinguir mayúsculas con % y _ literales (RULE-027) y errores 400/404 (R8 de 001).
// Solo se usa con CATALOGO_SIMULADO=1.

import datos from "./datos-catalogo.json";
import { ErrorApi } from "@/lib/api";
import type { CategoriaRaiz, DetalleCategoria, LibroResumen, PaginaLibros, Referencia } from "@/lib/catalogo";

interface LibroSimulado {
  id: number;
  titulo: string;
  isbn: string;
  autores: Referencia[];
  precioVenta: string;
  destacado: boolean;
  categoriaId: number | null;
}

const categorias: { id: number; nombre: string; padreId: number | null }[] = datos.categorias;
const relaciones: number[][] = datos.relaciones;
const libros: LibroSimulado[] = datos.libros;

/** Orden binario de cadenas, como COLLATE "C". */
const porTexto = (a: string, b: string) => (a < b ? -1 : a > b ? 1 : 0);
const porNombre = (a: Referencia, b: Referencia) => porTexto(a.nombre, b.nombre);
const porTitulo = (a: LibroSimulado, b: LibroSimulado) => porTexto(a.titulo, b.titulo);
const ref = (c: { id: number; nombre: string }): Referencia => ({ id: c.id, nombre: c.nombre });

function resumen(l: LibroSimulado): LibroResumen {
  // Las miniaturas aún no están copiadas (copiar-portadas.sh): se muestra el marcador.
  return { id: l.id, titulo: l.titulo, autores: l.autores, precioVenta: l.precioVenta, moneda: "EUR", miniatura: null };
}

function paginar(lista: LibroSimulado[], pagina: number, tamano: number): PaginaLibros {
  comprobarPagina(pagina);
  return {
    pagina,
    tamano,
    totalElementos: lista.length,
    totalPaginas: Math.ceil(lista.length / tamano),
    elementos: lista.slice(pagina * tamano, (pagina + 1) * tamano).map(resumen),
  };
}

function comprobarPagina(pagina: number) {
  if (!Number.isInteger(pagina) || pagina < 0) {
    throw new ErrorApi(400, { title: "Parámetros no válidos", status: 400, errores: [{ campo: "pagina", mensaje: "Debe ser 0 o mayor." }] });
  }
}

function buscarCategoria(id: number) {
  const c = categorias.find((x) => x.id === id);
  if (!c) throw new ErrorApi(404, { title: "Categoría no encontrada", status: 404, detail: `No existe la categoría ${id}.` });
  return c;
}

const subcategoriasDe = (id: number) => categorias.filter((c) => c.padreId === id).map(ref).sort(porNombre);

export async function listarCategorias(): Promise<CategoriaRaiz[]> {
  return categorias
    .filter((c) => c.padreId === null)
    .map((c) => ({ ...ref(c), subcategorias: subcategoriasDe(c.id) }))
    .sort(porNombre);
}

export async function obtenerCategoria(id: number): Promise<DetalleCategoria> {
  const c = buscarCategoria(id);
  const padre = c.padreId === null ? null : ref(buscarCategoria(c.padreId));
  const relacionadas = relaciones
    .filter(([origen]) => origen === id)
    .map(([, destino]) => ref(buscarCategoria(destino)))
    .sort(porNombre);
  return { ...ref(c), padre, subcategorias: subcategoriasDe(id), relacionadas };
}

export async function listarLibrosDeCategoria(id: number, pagina: number): Promise<PaginaLibros> {
  buscarCategoria(id);
  const ids = new Set([id, ...subcategoriasDe(id).map((s) => s.id)]);
  return paginar(libros.filter((l) => l.categoriaId !== null && ids.has(l.categoriaId)).sort(porTitulo), pagina, 20);
}

export async function listarDestacados(): Promise<LibroResumen[]> {
  return libros.filter((l) => l.destacado).sort(porTitulo).map(resumen);
}

export async function buscarLibros(q: string, pagina: number): Promise<PaginaLibros> {
  const texto = q.trim().toLowerCase();
  if (texto.length > 100) {
    throw new ErrorApi(400, { title: "Parámetros no válidos", status: 400, errores: [{ campo: "q", mensaje: "Como máximo 100 caracteres." }] });
  }
  const coincide = (l: LibroSimulado) =>
    texto === "" ||
    l.titulo.toLowerCase().includes(texto) ||
    l.isbn.toLowerCase().includes(texto) ||
    l.autores.some((a) => a.nombre.toLowerCase().includes(texto));
  return paginar(libros.filter(coincide).sort(porTitulo), pagina, 10);
}
