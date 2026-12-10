// Acceso al catálogo según specs/001-catalogo-navegacion/contracts/catalogo.openapi.yaml.
// Con CATALOGO_SIMULADO=1 usa los datos simulados (generados de la semilla del legacy) en lugar de
// la API, para desarrollar y probar las pantallas antes de que exista el backend.

import { pedirApi } from "./api";
import * as simulado from "@/simulacion/catalogo-simulado";

export interface Referencia {
  id: number;
  nombre: string;
}

export interface CategoriaRaiz extends Referencia {
  subcategorias: Referencia[];
}

export interface DetalleCategoria extends Referencia {
  padre: Referencia | null;
  subcategorias: Referencia[];
  relacionadas: Referencia[];
}

export interface LibroResumen {
  id: number;
  titulo: string;
  autores: Referencia[];
  precioVenta: string;
  moneda: "EUR";
  miniatura: string | null;
}

export interface Pagina<T> {
  pagina: number;
  tamano: number;
  totalElementos: number;
  totalPaginas: number;
  elementos: T[];
}

export type PaginaLibros = Pagina<LibroResumen>;

/** Longitud máxima de la búsqueda (contrato de 001). */
export const MAX_BUSQUEDA = 100;

const usarSimulacion = () => process.env.CATALOGO_SIMULADO === "1";

export function listarCategorias(): Promise<CategoriaRaiz[]> {
  return usarSimulacion() ? simulado.listarCategorias() : pedirApi("/catalogo/categorias");
}

export function obtenerCategoria(id: number): Promise<DetalleCategoria> {
  return usarSimulacion() ? simulado.obtenerCategoria(id) : pedirApi(`/catalogo/categorias/${id}`);
}

/** `pagina` empieza en 0, como en la API. */
export function listarLibrosDeCategoria(id: number, pagina: number): Promise<PaginaLibros> {
  return usarSimulacion()
    ? simulado.listarLibrosDeCategoria(id, pagina)
    : pedirApi(`/catalogo/categorias/${id}/libros?pagina=${pagina}`);
}

export function listarDestacados(): Promise<LibroResumen[]> {
  return usarSimulacion() ? simulado.listarDestacados() : pedirApi("/catalogo/destacados");
}

/** `pagina` empieza en 0, como en la API. */
export function buscarLibros(q: string, pagina: number): Promise<PaginaLibros> {
  if (usarSimulacion()) return simulado.buscarLibros(q, pagina);
  const params = new URLSearchParams({ q, pagina: String(pagina) });
  return pedirApi(`/catalogo/libros?${params}`);
}
