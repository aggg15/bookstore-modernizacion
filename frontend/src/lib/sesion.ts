// Cliente de la sesión del cliente (004, contracts/sesion.openapi.yaml).
// - La sesión va en la cookie HttpOnly SESION: aquí solo se sabe quién la tiene preguntando a la API.
// - Iniciar sesión devuelve el carrito ya combinado: se emite «carrito-cambiado» para la cabecera.
// - Tras iniciar o cerrar sesión se emite «sesion-cambiada» en window.

import { pedirApi } from "./api";
import { type Carrito, EVENTO_CARRITO } from "./carrito";

export interface EstadoSesion {
  usuario: string | null;
}

export interface ResultadoSesion {
  usuario: string;
  carrito: Carrito;
  avisos: string[];
}

export const EVENTO_SESION = "sesion-cambiada";
const CLAVE_AVISOS = "bookstore.avisos-sesion";

const CARRITO_VACIO: Carrito = {
  lineas: [],
  unidades: 0,
  total: "0.00",
  moneda: "EUR",
  limites: { cantidadMaxima: 99, lineasMaximas: 50 },
};

function emitir(usuario: string | null, carrito: Carrito) {
  window.dispatchEvent(new CustomEvent<Carrito>(EVENTO_CARRITO, { detail: carrito }));
  window.dispatchEvent(new CustomEvent<EstadoSesion>(EVENTO_SESION, { detail: { usuario } }));
}

export function obtenerSesion(): Promise<EstadoSesion> {
  return pedirApi<EstadoSesion>("/sesion", { cache: "no-store" });
}

/** POST, PUT y DELETE necesitan el token CSRF (D08): si aún no está la cookie, la deja GET /api/sesion. */
export async function asegurarTokenCsrf() {
  if (!document.cookie.split("; ").some((c) => c.startsWith("XSRF-TOKEN="))) {
    await obtenerSesion();
  }
}

export async function iniciarSesion(usuario: string, contrasena: string): Promise<ResultadoSesion> {
  await asegurarTokenCsrf();
  const r = await pedirApi<ResultadoSesion>("/sesion", {
    method: "POST",
    body: JSON.stringify({ usuario, contrasena }),
  });
  emitir(r.usuario, r.carrito);
  return r;
}

/** Cierra la sesión: el navegador queda como un visitante nuevo, con el carrito vacío (FR-009). */
export async function cerrarSesion(): Promise<void> {
  await asegurarTokenCsrf();
  await pedirApi<void>("/sesion", { method: "DELETE" });
  emitir(null, CARRITO_VACIO);
}

/**
 * A dónde volver tras iniciar sesión (FR-005): solo a rutas de la propia tienda. Se resuelve con el mismo
 * parser de URL que el navegador, que quita tabuladores y saltos de línea («/\t/otro.sitio» es
 * «//otro.sitio») y trata «\» como «/». La propia página de inicio de sesión lleva a la portada.
 */
export function destinoSeguro(volver: string | null | undefined): string {
  if (!volver || !volver.startsWith("/")) return "/";
  const base = "http://tienda.invalid";
  let destino: URL;
  try {
    destino = new URL(volver, base);
  } catch {
    return "/";
  }
  if (destino.origin !== base || destino.pathname.startsWith("/iniciar-sesion")) return "/";
  return destino.pathname + destino.search + destino.hash;
}

/** Guarda los avisos de la combinación para la página de destino (FR-007). */
export function guardarAvisos(avisos: string[]) {
  if (avisos.length) sessionStorage.setItem(CLAVE_AVISOS, JSON.stringify(avisos));
  else sessionStorage.removeItem(CLAVE_AVISOS);
}

/** Lee los avisos guardados y los borra: se muestran una sola vez. */
export function tomarAvisos(): string[] {
  const guardados = sessionStorage.getItem(CLAVE_AVISOS);
  sessionStorage.removeItem(CLAVE_AVISOS);
  try {
    const avisos: unknown = guardados ? JSON.parse(guardados) : [];
    return Array.isArray(avisos) ? avisos.filter((a): a is string => typeof a === "string") : [];
  } catch {
    return [];
  }
}
