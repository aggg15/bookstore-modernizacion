import { formatearImporte } from "@/lib/formato";

/** Total del carrito (RULE-005), en una región que anuncia los cambios (FR-018). */
export function ResumenCarrito({ total, unidades }: { total: string; unidades: number }) {
  return (
    <div aria-live="polite" className="mt-4 flex flex-wrap items-baseline justify-end gap-x-3 text-lg">
      <span className="text-sm text-texto-suave">
        {unidades} {unidades === 1 ? "artículo" : "artículos"}
      </span>
      <p data-testid="total-carrito" className="font-bold">
        Total: {formatearImporte(total)}
      </p>
    </div>
  );
}
