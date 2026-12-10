import { Paginacion } from "@/components/catalogo/Paginacion";
import { Vacio } from "@/components/estado/Vacio";
import { formatearFecha } from "@/lib/fecha";
import { listarComentarios } from "@/lib/ficha";

/**
 * Comentarios del más antiguo al más reciente, 10 por página (FR-012, FR-013, RULE-030, RULE-031).
 * Sin enlaces de editar ni borrar (FR-021). `params` conserva la página de reseñas en los enlaces.
 */
export async function ListaComentarios({ libroId, pagina, params }: { libroId: number; pagina: number; params: Record<string, string> }) {
  const resultado = await listarComentarios(libroId, pagina);
  if (resultado.totalElementos === 0) return <Vacio>Todavía no hay comentarios sobre este libro.</Vacio>;
  if (resultado.elementos.length === 0) return <Vacio>No hay comentarios en esta página.</Vacio>;
  return (
    <>
      <ol aria-label="Comentarios" className="space-y-3">
        {resultado.elementos.map((c) => (
          <li key={c.id} className="rounded border border-borde p-3">
            <p className="text-sm text-texto-suave">
              <time dateTime={c.creadoEn}>{formatearFecha(c.creadoEn)}</time>
            </p>
            <p className="mt-1 whitespace-pre-line break-words">{c.texto}</p>
          </li>
        ))}
      </ol>
      <Paginacion
        pagina={resultado.pagina}
        totalPaginas={resultado.totalPaginas}
        ruta={`/libros/${libroId}`}
        params={params}
        parametro="comentarios"
        etiqueta="Páginas de comentarios"
      />
    </>
  );
}
