"use client";

import Link from "next/link";
import { useId, useRef, useState, type FormEvent } from "react";
import { ErrorApi } from "@/lib/api";
import { anadirAlCarrito, textoDeError } from "@/lib/carrito";

/** Convierte lo escrito en número sin corregirlo: la validación que manda es la del servidor. */
export function leerCantidad(valor: string): number {
  return valor.trim() === "" ? Number.NaN : Number(valor);
}

/** Mensaje del campo cantidad si el servidor lo ha rechazado (400 con errores[].campo). */
export function errorDeCantidad(error: unknown): string | undefined {
  if (error instanceof ErrorApi) return error.problema.errores?.find((e) => e.campo === "cantidad")?.mensaje;
  return undefined;
}

type Estado =
  | { tipo: "inicial" }
  | { tipo: "enviando" }
  | { tipo: "anadido"; cantidad: number }
  | { tipo: "error"; mensaje: string; campo?: string };

/** «Añadir al carrito» en la ficha del libro (003 FR-001, clarify Q2): cantidad que empieza en 1. */
export function AnadirAlCarrito({ libroId, titulo }: { libroId: number; titulo: string }) {
  const id = useId();
  const [valor, setValor] = useState("1");
  const [estado, setEstado] = useState<Estado>({ tipo: "inicial" });
  const enviando = useRef(false);

  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    if (enviando.current) return; // RULE-019: una sola alta aunque se pulse dos veces
    enviando.current = true;
    const cantidad = leerCantidad(valor);
    setEstado({ tipo: "enviando" });
    try {
      await anadirAlCarrito(libroId, cantidad);
      setEstado({ tipo: "anadido", cantidad });
    } catch (error) {
      setEstado({ tipo: "error", mensaje: textoDeError(error), campo: errorDeCantidad(error) });
    } finally {
      enviando.current = false;
    }
  }

  const campoInvalido = estado.tipo === "error" && estado.campo !== undefined;

  return (
    <form onSubmit={enviar} noValidate className="mt-3 flex flex-col gap-2">
      <div className="flex flex-wrap items-end gap-2">
        <div className="flex flex-col">
          <label htmlFor={`${id}-cantidad`} className="text-sm font-medium">
            Cantidad
          </label>
          <input
            id={`${id}-cantidad`}
            type="number"
            inputMode="numeric"
            min={1}
            max={99}
            step={1}
            value={valor}
            onChange={(e) => setValor(e.target.value)}
            aria-invalid={campoInvalido || undefined}
            aria-describedby={campoInvalido ? `${id}-error` : undefined}
            className="mt-1 min-h-11 w-20 rounded border border-borde px-2"
          />
        </div>
        <button
          type="submit"
          disabled={estado.tipo === "enviando"}
          className="min-h-11 rounded bg-marca px-4 font-medium text-white disabled:opacity-60"
        >
          Añadir al carrito
        </button>
      </div>
      {estado.tipo === "anadido" && (
        <p role="status" className="text-sm">
          Añadido: {estado.cantidad} × {titulo}.{" "}
          <Link href="/carrito" className="font-medium text-marca underline">
            Ver mi carrito
          </Link>
        </p>
      )}
      {estado.tipo === "error" && (
        <p id={`${id}-error`} role="alert" className="text-sm text-error">
          {estado.mensaje}
          {estado.campo && <> {estado.campo}</>}
        </p>
      )}
    </form>
  );
}
