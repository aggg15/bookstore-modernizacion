// Acceso al catálogo según specs/001-catalogo-navegacion/contracts/catalogo.openapi.yaml.
// Siempre por la API: la interfaz no repite reglas de negocio (constitución II). En las pruebas,
// API_URL apunta al doble de e2e/doble-api/ mientras no existe el backend.

import { pedirApi } from "./api";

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

export function listarCategorias(): Promise<CategoriaRaiz[]> {
  return pedirApi("/catalogo/categorias");
}

export function obtenerCategoria(id: number): Promise<DetalleCategoria> {
  return pedirApi(`/catalogo/categorias/${id}`);
}

/** `pagina` empieza en 0, como en la API. */
export function listarLibrosDeCategoria(id: number, pagina: number): Promise<PaginaLibros> {
  return pedirApi(`/catalogo/categorias/${id}/libros?pagina=${pagina}`);
}

export function listarDestacados(): Promise<LibroResumen[]> {
  return pedirApi("/catalogo/destacados");
}

/** `pagina` empieza en 0, como en la API. */
export function buscarLibros(q: string, pagina: number): Promise<PaginaLibros> {
  const params = new URLSearchParams({ q, pagina: String(pagina) });
  return pedirApi(`/catalogo/libros?${params}`);
}
