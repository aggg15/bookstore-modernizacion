"use client";

import Link from "next/link";
import { useRef, type KeyboardEvent } from "react";
import { type Carrito, cambiarCantidad, decrementar, incrementar, type LineaCarrito as Linea, quitar } from "@/lib/carrito";
import { formatearImporte } from "@/lib/formato";
import { leerCantidad } from "./AnadirAlCarrito";

const celda = "px-2 py-3 align-middle max-sm:block max-sm:p-0";
const botonCantidad =
  "inline-flex size-11 items-center justify-center rounded border border-borde text-lg font-semibold text-marca hover:bg-marca-fondo";

export type Operar = (accion: () => Promise<Carrito>) => Promise<boolean>;

/**
 * Una línea del carrito (003 FR-009) con «−», «+», la cantidad escrita y «Quitar» (FR-010 a FR-012).
 * Cada operación parte de la cantidad guardada en el servidor y pinta el carrito que devuelve.
 */
export function LineaCarrito({ linea, operar }: { linea: Linea; operar: Operar }) {
  const rechazada = useRef<string | null>(null);

  async function confirmarCantidad(valor: string) {
    if (valor === String(linea.cantidad) || valor === rechazada.current) return;
    const correcto = await operar(() => cambiarCantidad(linea.id, leerCantidad(valor)));
    rechazada.current = correcto ? null : valor;
  }

  function alPulsarTecla(e: KeyboardEvent<HTMLInputElement>) {
    if (e.key === "Enter") {
      e.preventDefault();
      rechazada.current = null; // con Intro se reintenta aunque ya se rechazara
      void confirmarCantidad(e.currentTarget.value);
    }
  }

  return (
    <tr role="row" className="border-b border-borde max-sm:grid max-sm:grid-cols-[3rem_1fr] max-sm:gap-x-3 max-sm:gap-y-2 max-sm:py-3">
      <td role="cell" className={`${celda} max-sm:row-span-5`}>
        {linea.miniatura ? (
          // eslint-disable-next-line @next/next/no-img-element -- miniaturas estáticas pequeñas de public/
          <img src={linea.miniatura} alt="" width={48} height={72} className="h-18 w-12 rounded object-cover" />
        ) : (
          <div aria-hidden="true" className="flex h-18 w-12 items-center justify-center rounded bg-marca-fondo text-xs text-texto-suave">
            Sin portada
          </div>
        )}
      </td>
      <th role="rowheader" scope="row" className={`${celda} text-left font-semibold`}>
        <Link href={`/libros/${linea.libroId}`} className="text-marca underline-offset-4 hover:underline">
          {linea.titulo}
        </Link>
      </th>
      <td role="cell" className={`${celda} text-right whitespace-nowrap max-sm:text-left`}>
        <span className="sm:sr-only">Precio unitario: </span>
        {formatearImporte(linea.importeUnitario)}
      </td>
      <td role="cell" className={`${celda} max-sm:text-left`}>
        <div className="flex items-center justify-center gap-1 max-sm:justify-start">
          <button
            type="button"
            onClick={() => void operar(() => decrementar(linea.id))}
            aria-label={`Quitar una unidad de ${linea.titulo}`}
            className={botonCantidad}
          >
            <span aria-hidden="true">−</span>
          </button>
          <input
            key={linea.cantidad}
            type="number"
            inputMode="numeric"
            min={1}
            max={99}
            step={1}
            defaultValue={linea.cantidad}
            aria-label={`Cantidad de ${linea.titulo}`}
            onKeyDown={alPulsarTecla}
            onBlur={(e) => void confirmarCantidad(e.currentTarget.value)}
            className="min-h-11 w-16 rounded border border-borde px-2 text-center"
          />
          <button
            type="button"
            onClick={() => void operar(() => incrementar(linea.id))}
            aria-label={`Añadir una unidad de ${linea.titulo}`}
            className={botonCantidad}
          >
            <span aria-hidden="true">+</span>
          </button>
        </div>
      </td>
      <td role="cell" className={`${celda} text-right font-semibold whitespace-nowrap max-sm:text-left`}>
        <span className="sm:sr-only">Importe: </span>
        {formatearImporte(linea.importeLinea)}
      </td>
      <td role="cell" className={`${celda} text-right max-sm:text-left`}>
        <button
          type="button"
          onClick={() => void operar(() => quitar(linea.id))}
          aria-label={`Quitar ${linea.titulo} del carrito`}
          className="min-h-11 rounded px-2 text-error underline underline-offset-4"
        >
          Quitar
        </button>
      </td>
    </tr>
  );
}
