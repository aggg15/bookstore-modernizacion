import Link from "next/link";
import type { CategoriaRaiz } from "@/lib/catalogo";

/** Categorías raíz con sus subcategorías, en orden alfabético en cada nivel (FR-001). */
export function ArbolCategorias({ categorias }: { categorias: CategoriaRaiz[] }) {
  return (
    <ul className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
      {categorias.map((raiz) => (
        <li key={raiz.id} className="rounded border border-borde p-3">
          <Link href={`/categorias/${raiz.id}`} className="font-semibold text-marca underline-offset-4 hover:underline">
            {raiz.nombre}
          </Link>
          {raiz.subcategorias.length > 0 && (
            <ul className="mt-2 space-y-1 border-l-2 border-marca-fondo pl-3" aria-label={`Subcategorías de ${raiz.nombre}`}>
              {raiz.subcategorias.map((s) => (
                <li key={s.id}>
                  <Link href={`/categorias/${s.id}`} className="inline-block py-1 text-marca underline-offset-4 hover:underline">
                    {s.nombre}
                  </Link>
                </li>
              ))}
            </ul>
          )}
        </li>
      ))}
    </ul>
  );
}
