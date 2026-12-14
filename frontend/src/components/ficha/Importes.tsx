import type { ReactNode } from "react";
import type { Importes as ImportesLibro } from "@/lib/ficha";
import { formatearImporte, formatearPorcentaje } from "@/lib/formato";

/**
 * Precio de venta destacado, precio de lista, descuento como porcentaje y ahorro (FR-002 a FR-006).
 * Solo presenta: los importes llegan calculados del servidor (RULE-001, RULE-002, RULE-026).
 * `carrito` ocupa el hueco reservado por FR-011 para «Añadir al carrito» (003 T042).
 */
export function Importes({ importes, carrito }: { importes: ImportesLibro; carrito?: ReactNode }) {
  const hayDescuento = Number(importes.descuento) > 0;
  return (
    <section aria-labelledby="titulo-precio" className="rounded border border-borde p-4">
      <h2 id="titulo-precio" className="sr-only">
        Precio
      </h2>
      <p className="text-3xl font-bold" data-testid="precio-venta">
        <span className="sr-only">Precio de venta: </span>
        {formatearImporte(importes.precioVenta)}
      </p>
      {hayDescuento ? (
        <dl className="mt-2 grid grid-cols-[auto_1fr] gap-x-3 gap-y-1 text-sm">
          <dt className="text-texto-suave">Precio de lista</dt>
          <dd>
            <s>{formatearImporte(importes.precioLista)}</s>
          </dd>
          <dt className="text-texto-suave">Descuento</dt>
          <dd>{formatearPorcentaje(importes.descuento)}</dd>
          <dt className="text-texto-suave">Ahorras</dt>
          <dd className="font-semibold">{formatearImporte(importes.ahorro)}</dd>
        </dl>
      ) : (
        <p className="mt-2 text-sm text-texto-suave">Sin descuento</p>
      )}
      {/* Hueco reservado para «Añadir al carrito» (FR-011), que lo ocupa 003 (T042). */}
      <div data-hueco="carrito">{carrito}</div>
    </section>
  );
}
