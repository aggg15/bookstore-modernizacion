import Link from "next/link";
import type { LineaCarrito as Linea } from "@/lib/carrito";
import { formatearImporte } from "@/lib/formato";

const celda = "px-2 py-3 align-middle max-sm:block max-sm:p-0";

/** Una línea del carrito: libro, precio unitario, cantidad e importe (003 FR-009). */
export function LineaCarrito({ linea }: { linea: Linea }) {
  return (
    <tr role="row" className="border-b border-borde max-sm:grid max-sm:grid-cols-[4rem_1fr] max-sm:gap-x-3 max-sm:gap-y-1 max-sm:py-3">
      <td role="cell" className={`${celda} max-sm:row-span-4`}>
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
      <td role="cell" className={`${celda} text-right max-sm:text-left`}>
        <span className="sm:sr-only">Precio unitario: </span>
        {formatearImporte(linea.importeUnitario)}
      </td>
      <td role="cell" className={`${celda} text-center max-sm:text-left`}>
        <span className="sm:sr-only">Cantidad: </span>
        {linea.cantidad}
      </td>
      <td role="cell" className={`${celda} text-right font-semibold max-sm:text-left`}>
        <span className="sm:sr-only">Importe: </span>
        {formatearImporte(linea.importeLinea)}
      </td>
    </tr>
  );
}
