import { MAX_BUSQUEDA } from "@/lib/catalogo";

/** Formulario de búsqueda: envía GET /buscar?q=… para que la búsqueda tenga dirección propia (FR-019). */
export function Buscador({ valor = "" }: { valor?: string }) {
  return (
    <form role="search" action="/buscar" method="get" className="flex flex-wrap items-end gap-2">
      <div className="flex min-w-0 flex-1 flex-col">
        <label htmlFor="busqueda" className="text-sm font-medium">
          Buscar por título, ISBN o autor
        </label>
        <input
          id="busqueda"
          name="q"
          type="search"
          defaultValue={valor}
          maxLength={MAX_BUSQUEDA}
          className="mt-1 min-h-11 w-full rounded border border-borde px-3"
        />
      </div>
      <button type="submit" className="min-h-11 rounded bg-marca px-4 font-medium text-white">
        Buscar
      </button>
    </form>
  );
}
