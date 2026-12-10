import type { Carrito } from "@/lib/carrito";
import { LineaCarrito, type Operar } from "./LineaCarrito";

const cabecera = "px-2 py-2 text-sm font-semibold";

/** Las líneas en el orden en que llegan del servidor, que es el de alta (003 FR-009). */
export function TablaCarrito({ carrito, operar }: { carrito: Carrito; operar: Operar }) {
  return (
    <table role="table" className="mt-4 w-full border-collapse max-sm:block">
      <caption className="sr-only">Libros en tu carrito</caption>
      <thead role="rowgroup" className="max-sm:sr-only">
        <tr role="row" className="border-b-2 border-borde">
          <th role="columnheader" scope="col" className={cabecera}>
            <span className="sr-only">Portada</span>
          </th>
          <th role="columnheader" scope="col" className={`${cabecera} text-left`}>Libro</th>
          <th role="columnheader" scope="col" className={`${cabecera} text-right`}>Precio unitario</th>
          <th role="columnheader" scope="col" className={`${cabecera} text-center`}>Cantidad</th>
          <th role="columnheader" scope="col" className={`${cabecera} text-right`}>Importe</th>
          <th role="columnheader" scope="col" className={cabecera}>
            <span className="sr-only">Acciones</span>
          </th>
        </tr>
      </thead>
      <tbody role="rowgroup" className="max-sm:block">
        {carrito.lineas.map((linea) => (
          <LineaCarrito key={linea.id} linea={linea} operar={operar} />
        ))}
      </tbody>
    </table>
  );
}
