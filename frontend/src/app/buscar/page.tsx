import type { Metadata } from "next";
import Link from "next/link";
import { Suspense } from "react";
import { Buscador } from "@/components/catalogo/Buscador";
import { ListaLibros } from "@/components/catalogo/ListaLibros";
import { Paginacion } from "@/components/catalogo/Paginacion";
import { Cargando } from "@/components/estado/Cargando";
import { Vacio } from "@/components/estado/Vacio";
import { buscarLibros, MAX_BUSQUEDA } from "@/lib/catalogo";
import { paginaDeLaUrl, textoDeLaUrl } from "@/lib/paginacion";

export const dynamic = "force-dynamic";

export async function generateMetadata({ searchParams }: PageProps<"/buscar">): Promise<Metadata> {
  const q = textoDeLaUrl((await searchParams).q).trim();
  return { title: q ? `Búsqueda «${q}»` : "Buscar" };
}

export default async function PaginaBuscar({ searchParams }: PageProps<"/buscar">) {
  const params = await searchParams;
  // Se recortan los espacios y la longitud máxima del contrato, para no provocar un 400.
  const q = textoDeLaUrl(params.q).trim().slice(0, MAX_BUSQUEDA);
  const pagina = paginaDeLaUrl(params.pagina);
  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold">Buscar libros</h1>
      <Buscador valor={q} />
      <Suspense key={`${q}|${pagina}`} fallback={<Cargando texto="Buscando…" />}>
        <Resultados q={q} pagina={pagina} />
      </Suspense>
    </div>
  );
}

async function Resultados({ q, pagina }: { q: string; pagina: number }) {
  const resultado = await buscarLibros(q, pagina);
  if (resultado.totalElementos === 0) {
    return <Vacio>No hay libros que coincidan con «{q}».</Vacio>;
  }
  const params: Record<string, string> = q ? { q } : {};
  const ruta = q ? `/buscar?${new URLSearchParams(params)}` : "/buscar";
  return (
    <section aria-labelledby="titulo-resultados">
      <h2 id="titulo-resultados" className="sr-only">
        Resultados
      </h2>
      <p role="status" className="mb-3 text-sm text-texto-suave">
        {resultado.totalElementos === 1 ? "1 libro" : `${resultado.totalElementos} libros`}
        {q ? ` para «${q}»` : " en el catálogo"}
      </p>
      {resultado.elementos.length === 0 ? (
        <Vacio>
          No hay resultados en esta página.{" "}
          <Link href={ruta} className="text-marca underline">
            Ir a la primera página
          </Link>
        </Vacio>
      ) : (
        <>
          <ListaLibros libros={resultado.elementos} etiqueta="Resultados de la búsqueda" />
          <Paginacion pagina={resultado.pagina} totalPaginas={resultado.totalPaginas} ruta="/buscar" params={params} />
        </>
      )}
    </section>
  );
}
