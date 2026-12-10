import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { ListaLibros } from "@/components/catalogo/ListaLibros";
import { Paginacion } from "@/components/catalogo/Paginacion";
import { Cargando } from "@/components/estado/Cargando";
import { Vacio } from "@/components/estado/Vacio";
import { ErrorApi } from "@/lib/api";
import { listarLibrosDeCategoria, obtenerCategoria, type DetalleCategoria } from "@/lib/catalogo";
import { paginaDeLaUrl } from "@/lib/paginacion";

export const dynamic = "force-dynamic";

/** Carga la categoría o responde 404 (también con un identificador no numérico: 400 en la API). */
async function cargarCategoria(id: string): Promise<DetalleCategoria> {
  if (!/^\d+$/.test(id)) notFound();
  try {
    return await obtenerCategoria(Number(id));
  } catch (e) {
    if (e instanceof ErrorApi && (e.status === 404 || e.status === 400)) notFound();
    throw e;
  }
}

export async function generateMetadata({ params }: PageProps<"/categorias/[id]">): Promise<Metadata> {
  const { id } = await params;
  try {
    return { title: (await cargarCategoria(id)).nombre };
  } catch (e) {
    // Si la API falla, la página de error debe seguir teniendo título (WCAG 2.4.2); el error lo
    // muestra la página. notFound() sí se propaga.
    if (e instanceof ErrorApi) return { title: "No se ha podido cargar la categoría" };
    throw e;
  }
}

export default async function PaginaCategoria({ params, searchParams }: PageProps<"/categorias/[id]">) {
  const { id } = await params;
  const pagina = paginaDeLaUrl((await searchParams).pagina);
  const categoria = await cargarCategoria(id);

  return (
    <div className="space-y-6">
      <nav aria-label="Ruta de navegación">
        <ol className="flex flex-wrap gap-2 text-sm">
          <li>
            <Link href="/" className="text-marca underline">
              Inicio
            </Link>
          </li>
          {categoria.padre && (
            <li>
              <span aria-hidden="true">› </span>
              <Link href={`/categorias/${categoria.padre.id}`} className="text-marca underline">
                {categoria.padre.nombre}
              </Link>
            </li>
          )}
          <li aria-current="page">
            <span aria-hidden="true">› </span>
            {categoria.nombre}
          </li>
        </ol>
      </nav>

      <h1 className="text-2xl font-bold">{categoria.nombre}</h1>

      {categoria.subcategorias.length > 0 && (
        <section aria-labelledby="titulo-subcategorias">
          <h2 id="titulo-subcategorias" className="mb-2 text-lg font-semibold">
            Subcategorías
          </h2>
          <ListaEnlaces categorias={categoria.subcategorias} />
        </section>
      )}

      <section aria-labelledby="titulo-libros">
        <h2 id="titulo-libros" className="mb-3 text-lg font-semibold">
          Libros
        </h2>
        <Suspense key={pagina} fallback={<Cargando texto="Cargando los libros…" />}>
          <LibrosDeCategoria id={categoria.id} pagina={pagina} />
        </Suspense>
      </section>

      {categoria.relacionadas.length > 0 && (
        <section aria-labelledby="titulo-relacionadas">
          <h2 id="titulo-relacionadas" className="mb-2 text-lg font-semibold">
            Categorías relacionadas
          </h2>
          <ListaEnlaces categorias={categoria.relacionadas} />
        </section>
      )}
    </div>
  );
}

function ListaEnlaces({ categorias }: { categorias: { id: number; nombre: string }[] }) {
  return (
    <ul className="flex flex-wrap gap-2">
      {categorias.map((c) => (
        <li key={c.id}>
          <Link href={`/categorias/${c.id}`} className="inline-flex min-h-11 items-center rounded border border-borde px-3 text-marca hover:bg-marca-fondo">
            {c.nombre}
          </Link>
        </li>
      ))}
    </ul>
  );
}

async function LibrosDeCategoria({ id, pagina }: { id: number; pagina: number }) {
  const resultado = await listarLibrosDeCategoria(id, pagina);
  if (resultado.totalElementos === 0) return <Vacio>No hay libros en esta categoría todavía.</Vacio>;
  if (resultado.elementos.length === 0) {
    return (
      <Vacio>
        No hay libros en esta página.{" "}
        <Link href={`/categorias/${id}`} className="text-marca underline">
          Ir a la primera página
        </Link>
      </Vacio>
    );
  }
  return (
    <>
      <p className="mb-3 text-sm text-texto-suave">
        {resultado.totalElementos === 1 ? "1 libro" : `${resultado.totalElementos} libros`}
      </p>
      <ListaLibros libros={resultado.elementos} etiqueta="Libros de la categoría" />
      <Paginacion pagina={resultado.pagina} totalPaginas={resultado.totalPaginas} ruta={`/categorias/${id}`} />
    </>
  );
}
