import type { Metadata } from "next";
import Link from "next/link";
import { notFound } from "next/navigation";
import { Suspense } from "react";
import { Cargando } from "@/components/estado/Cargando";
import { AnadirAlCarrito } from "@/components/carrito/AnadirAlCarrito";
import { Importes } from "@/components/ficha/Importes";
import { ListaComentarios } from "@/components/ficha/ListaComentarios";
import { ListaResenas } from "@/components/ficha/ListaResenas";
import { ParticipacionLibro } from "@/components/ficha/ParticipacionLibro";
import { Valoracion } from "@/components/ficha/Valoracion";
import { ErrorApi } from "@/lib/api";
import { obtenerFicha, type FichaLibro } from "@/lib/ficha";
import { paginaDeLaUrl } from "@/lib/paginacion";

export const dynamic = "force-dynamic";

/** Carga la ficha o responde 404 (también con un identificador no numérico: 400 en la API, R8). */
async function cargarFicha(id: string): Promise<FichaLibro> {
  if (!/^\d+$/.test(id)) notFound();
  try {
    return await obtenerFicha(Number(id));
  } catch (e) {
    if (e instanceof ErrorApi && (e.status === 404 || e.status === 400)) notFound();
    throw e;
  }
}

export async function generateMetadata({ params }: PageProps<"/libros/[id]">): Promise<Metadata> {
  const { id } = await params;
  try {
    return { title: (await cargarFicha(id)).titulo };
  } catch (e) {
    // Si la API falla, la página de error sigue teniendo título (WCAG 2.4.2); notFound() se propaga.
    if (e instanceof ErrorApi) return { title: "No se ha podido cargar el libro" };
    throw e;
  }
}

/**
 * Ficha de libro (002, historias 1 a 3). El precio de venta queda arriba, visible sin desplazarse
 * (SC-005). Comentar y valorar, con sesión, van antes de la lista de comentarios.
 */
export default async function PaginaFicha({ params, searchParams }: PageProps<"/libros/[id]">) {
  const { id } = await params;
  const consulta = await searchParams;
  const libro = await cargarFicha(id);
  const paginaComentarios = paginaDeLaUrl(consulta.comentarios);
  const paginaResenas = paginaDeLaUrl(consulta.resenas);
  const autores = libro.autores.map((a) => a.nombre).join(", ");

  // Cada paginación conserva la página de la otra en sus enlaces.
  const conResenas: Record<string, string> = paginaResenas > 0 ? { resenas: String(paginaResenas + 1) } : {};
  const conComentarios: Record<string, string> = paginaComentarios > 0 ? { comentarios: String(paginaComentarios + 1) } : {};

  return (
    <article className="space-y-8">
      <nav aria-label="Ruta de navegación">
        <ol className="flex flex-wrap gap-2 text-sm">
          <li>
            <Link href="/" className="text-marca underline">
              Inicio
            </Link>
          </li>
          {libro.categoria && (
            <li>
              <span aria-hidden="true">› </span>
              <Link href={`/categorias/${libro.categoria.id}`} className="text-marca underline">
                {libro.categoria.nombre}
              </Link>
            </li>
          )}
          <li aria-current="page" className="min-w-0 break-words">
            <span aria-hidden="true">› </span>
            {libro.titulo}
          </li>
        </ol>
      </nav>

      <div className="grid gap-6 md:grid-cols-[minmax(0,1fr)_18rem]">
        <div className="min-w-0 space-y-3">
          <h1 className="text-2xl font-bold break-words">{libro.titulo}</h1>
          {autores && <p className="text-texto-suave">{autores}</p>}
          <Valoracion valoracion={libro.valoracion} />
        </div>
        <div className="md:row-span-2">
          <Importes importes={libro.importes} carrito={<AnadirAlCarrito libroId={libro.id} titulo={libro.titulo} />} />
        </div>
        <div className="flex min-w-0 flex-col gap-4 sm:flex-row">
          {libro.portada ? (
            // eslint-disable-next-line @next/next/no-img-element -- portadas estáticas de public/
            <img src={libro.portada} alt={`Portada de «${libro.titulo}»`} width={160} height={240} className="h-60 w-40 shrink-0 rounded object-cover" />
          ) : (
            <div role="img" aria-label="Sin portada" className="flex h-60 w-40 shrink-0 items-center justify-center rounded bg-marca-fondo text-sm text-texto-suave">
              Sin portada
            </div>
          )}
          <dl className="grid grid-cols-[auto_1fr] content-start gap-x-3 gap-y-1 text-sm">
            <dt className="text-texto-suave">ISBN</dt>
            <dd data-testid="isbn">{libro.isbn}</dd>
            <dt className="text-texto-suave">Categoría</dt>
            <dd>
              {libro.categoria ? (
                <Link href={`/categorias/${libro.categoria.id}`} className="text-marca underline">
                  {libro.categoria.nombre}
                </Link>
              ) : (
                "Sin categoría"
              )}
            </dd>
            {libro.idioma && (
              <>
                <dt className="text-texto-suave">Idioma</dt>
                <dd>{libro.idioma}</dd>
              </>
            )}
            {libro.paginas && (
              <>
                <dt className="text-texto-suave">Páginas</dt>
                <dd>{libro.paginas}</dd>
              </>
            )}
            {libro.publicado && (
              <>
                <dt className="text-texto-suave">Publicado</dt>
                <dd>{libro.publicado}</dd>
              </>
            )}
          </dl>
        </div>
      </div>

      {libro.descripcion && (
        <section aria-labelledby="titulo-descripcion">
          <h2 id="titulo-descripcion" className="mb-2 text-lg font-semibold">
            Descripción
          </h2>
          <p className="whitespace-pre-line break-words">{libro.descripcion}</p>
        </section>
      )}

      <section aria-labelledby="titulo-comentarios">
        <h2 id="titulo-comentarios" className="mb-3 text-lg font-semibold">
          Comentarios <span className="text-base font-normal text-texto-suave">({libro.numComentarios})</span>
        </h2>
        <div className="mb-6">
          <ParticipacionLibro libroId={libro.id} />
        </div>
        <Suspense key={paginaComentarios} fallback={<Cargando texto="Cargando los comentarios…" />}>
          <ListaComentarios libroId={libro.id} pagina={paginaComentarios} params={conResenas} />
        </Suspense>
      </section>

      <section aria-labelledby="titulo-resenas">
        <h2 id="titulo-resenas" className="mb-3 text-lg font-semibold">
          Reseñas editoriales <span className="text-base font-normal text-texto-suave">({libro.numResenas})</span>
        </h2>
        <Suspense key={paginaResenas} fallback={<Cargando texto="Cargando las reseñas…" />}>
          <ListaResenas libroId={libro.id} pagina={paginaResenas} params={conComentarios} />
        </Suspense>
      </section>
    </article>
  );
}
