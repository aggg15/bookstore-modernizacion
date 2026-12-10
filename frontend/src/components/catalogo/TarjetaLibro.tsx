import Link from "next/link";
import type { LibroResumen } from "@/lib/catalogo";
import { formatearImporte } from "@/lib/formato";

/** Libro de un listado: miniatura, título (enlace a la ficha de 002), autores y precio (FR-005). */
export function TarjetaLibro({ libro }: { libro: LibroResumen }) {
  const autores = libro.autores.map((a) => a.nombre).join(", ");
  return (
    <article className="flex h-full gap-3 rounded border border-borde p-3">
      {libro.miniatura ? (
        // eslint-disable-next-line @next/next/no-img-element -- miniaturas estáticas pequeñas de public/
        <img src={libro.miniatura} alt="" width={64} height={96} className="h-24 w-16 shrink-0 rounded object-cover" />
      ) : (
        <div aria-hidden="true" className="flex h-24 w-16 shrink-0 items-center justify-center rounded bg-marca-fondo text-xs text-texto-suave">
          Sin portada
        </div>
      )}
      <div className="min-w-0">
        <h3 className="font-semibold leading-snug">
          <Link href={`/libros/${libro.id}`} className="text-marca underline-offset-4 hover:underline">
            {libro.titulo}
          </Link>
        </h3>
        {autores && <p className="mt-1 text-sm text-texto-suave">{autores}</p>}
        <p className="mt-2 font-semibold">
          <span className="sr-only">Precio: </span>
          {formatearImporte(libro.precioVenta)}
        </p>
      </div>
    </article>
  );
}
