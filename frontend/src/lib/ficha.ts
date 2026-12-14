// Ficha de libro según specs/002-catalogo-ficha-libro/contracts/ficha-libro.openapi.yaml.
// Los importes llegan calculados del backend como cadenas con dos decimales (RULE-001, RULE-002):
// aquí solo se piden; el formato está en formato.ts.

import { pedirApi } from "./api";
import { asegurarTokenCsrf } from "./sesion";
import type { Pagina, Referencia } from "./catalogo";

export interface Importes {
  precioLista: string;
  descuento: string;
  precioVenta: string;
  ahorro: string;
  moneda: "EUR";
}

export interface Valoracion {
  /** Media con un decimal («4.5») o null si no hay votos. */
  media: string | null;
  votos: number;
}

export interface FichaLibro {
  id: number;
  titulo: string;
  isbn: string;
  descripcion: string | null;
  categoria: Referencia | null;
  autores: Referencia[];
  idioma: string | null;
  paginas: string | null;
  publicado: string | null;
  portada: string | null;
  importes: Importes;
  valoracion: Valoracion;
  numComentarios: number;
  numResenas: number;
}

export interface Comentario {
  id: number;
  texto: string;
  creadoEn: string;
}

export interface Resena {
  id: number;
  revisor: string | null;
  texto: string;
  creadaEn: string | null;
}

export function obtenerFicha(id: number): Promise<FichaLibro> {
  return pedirApi(`/catalogo/libros/${id}`);
}

/** `pagina` empieza en 0, como en la API. 10 por página (RULE-030). */
export function listarComentarios(id: number, pagina: number): Promise<Pagina<Comentario>> {
  return pedirApi(`/catalogo/libros/${id}/comentarios?pagina=${pagina}`);
}

/** `pagina` empieza en 0, como en la API. 5 por página (RULE-030). */
export function listarResenas(id: number, pagina: number): Promise<Pagina<Resena>> {
  return pedirApi(`/catalogo/libros/${id}/resenas?pagina=${pagina}`);
}

/** Publica un comentario (historia 3): exige sesión (RULE-010); fecha y autor los pone el servidor (RULE-012). */
export async function publicarComentario(id: number, texto: string): Promise<Comentario> {
  await asegurarTokenCsrf();
  return pedirApi(`/catalogo/libros/${id}/comentarios`, { method: "POST", body: JSON.stringify({ texto }) });
}

/** Da o cambia el voto del cliente (1–5) y devuelve la valoración media (RULE-006, RULE-011). */
export async function valorarLibro(id: number, valor: number): Promise<Valoracion> {
  await asegurarTokenCsrf();
  return pedirApi(`/catalogo/libros/${id}/valoracion`, { method: "PUT", body: JSON.stringify({ valor }) });
}
