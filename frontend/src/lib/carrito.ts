// Cliente del carrito (003, contracts/carrito.openapi.yaml).
// - Solo desde el navegador: la cookie CARRITO es HttpOnly y los componentes de servidor no la
//   tienen (research R9).
// - Todas las operaciones devuelven el carrito completo: se pinta tal cual, sin calcular nada aquí
//   (FR-008).
// - Tras cada cambio se emite «carrito-cambiado» en window con el carrito como detalle.

import { pedirApi, type Problema } from "./api";

export interface LineaCarrito {
  id: number;
  libroId: number;
  titulo: string;
  miniatura: string | null;
  importeUnitario: string;
  cantidad: number;
  importeLinea: string;
}

export interface Carrito {
  lineas: LineaCarrito[];
  unidades: number;
  total: string;
  moneda: "EUR";
  limites: { cantidadMaxima: number; lineasMaximas: number };
}

export const EVENTO_CARRITO = "carrito-cambiado";

function avisar(carrito: Carrito): Carrito {
  window.dispatchEvent(new CustomEvent<Carrito>(EVENTO_CARRITO, { detail: carrito }));
  return carrito;
}

async function cambiar(ruta: string, opciones: RequestInit): Promise<Carrito> {
  return avisar(await pedirApi<Carrito>(ruta, opciones));
}

export function obtenerCarrito(): Promise<Carrito> {
  return pedirApi<Carrito>("/carrito", { cache: "no-store" });
}

/**
 * Spring Security deja la cookie XSRF-TOKEN con la primera respuesta del backend. Si alguien pulsa
 * «Añadir» antes de que el indicador de la cabecera haya pedido el carrito, se pide aquí primero.
 */
async function asegurarTokenCsrf(): Promise<void> {
  if (!document.cookie.split("; ").some((c) => c.startsWith("XSRF-TOKEN="))) await obtenerCarrito();
}

export async function anadirAlCarrito(libroId: number, cantidad: number): Promise<Carrito> {
  await asegurarTokenCsrf();
  return cambiar("/carrito/lineas", { method: "POST", body: JSON.stringify({ libroId, cantidad }) });
}

export function incrementar(lineaId: number): Promise<Carrito> {
  return cambiar(`/carrito/lineas/${lineaId}/incremento`, { method: "POST" });
}

export function decrementar(lineaId: number): Promise<Carrito> {
  return cambiar(`/carrito/lineas/${lineaId}/decremento`, { method: "POST" });
}

export function cambiarCantidad(lineaId: number, cantidad: number): Promise<Carrito> {
  return cambiar(`/carrito/lineas/${lineaId}/cantidad`, { method: "PUT", body: JSON.stringify({ cantidad }) });
}

export function quitar(lineaId: number): Promise<Carrito> {
  return cambiar(`/carrito/lineas/${lineaId}`, { method: "DELETE" });
}

/** Texto para el usuario de un error de la API: title, detail y los mensajes de los campos. */
export function textoDeError(error: unknown): string {
  if (error && typeof error === "object" && "problema" in error) {
    const p = (error as { problema: Problema }).problema;
    // Con errores de campo, el detail («Revisa los parámetros indicados en «errores».») es para quien usa
    // la API; a la persona le sirve el mensaje de cada campo (RULE-009).
    const errores = (p.errores ?? []).map((e) => e.mensaje);
    const partes = [p.title, ...(errores.length ? errores : [p.detail])]
      .map((t) => t?.trim().replace(/\.+$/, ""))
      .filter(Boolean);
    if (partes.length) return `${partes.join(". ")}.`;
  }
  return "No se ha podido conectar con la tienda.";
}
