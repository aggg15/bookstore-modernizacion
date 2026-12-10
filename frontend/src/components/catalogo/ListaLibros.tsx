import type { LibroResumen } from "@/lib/catalogo";
import { TarjetaLibro } from "./TarjetaLibro";

export function ListaLibros({ libros, etiqueta }: { libros: LibroResumen[]; etiqueta: string }) {
  return (
    <ul aria-label={etiqueta} className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
      {libros.map((l) => (
        <li key={l.id}>
          <TarjetaLibro libro={l} />
        </li>
      ))}
    </ul>
  );
}
