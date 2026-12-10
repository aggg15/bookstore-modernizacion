import { Paginacion } from "@/components/catalogo/Paginacion";
import { Vacio } from "@/components/estado/Vacio";
import { formatearFecha } from "@/lib/fecha";
import { listarResenas } from "@/lib/ficha";

/**
 * Reseñas editoriales de la más reciente a la más antigua, 5 por página, de solo lectura
 * (FR-014, FR-015, RULE-018, RULE-023, RULE-030). Nadie ve «Editar» ni «Borrar».
 */
export async function ListaResenas({ libroId, pagina, params }: { libroId: number; pagina: number; params: Record<string, string> }) {
  const resultado = await listarResenas(libroId, pagina);
  if (resultado.totalElementos === 0) return <Vacio>Este libro no tiene reseñas editoriales.</Vacio>;
  if (resultado.elementos.length === 0) return <Vacio>No hay reseñas en esta página.</Vacio>;
  return (
    <>
      <ol aria-label="Reseñas editoriales" className="space-y-3">
        {resultado.elementos.map((r) => (
          <li key={r.id} className="rounded border border-borde p-3">
            <p className="text-sm text-texto-suave">
              {r.revisor ?? "Reseña editorial"}
              {r.creadaEn && (
                <>
                  {" · "}
                  <time dateTime={r.creadaEn}>{formatearFecha(r.creadaEn)}</time>
                </>
              )}
            </p>
            <p className="mt-1 whitespace-pre-line break-words">{r.texto}</p>
          </li>
        ))}
      </ol>
      <Paginacion
        pagina={resultado.pagina}
        totalPaginas={resultado.totalPaginas}
        ruta={`/libros/${libroId}`}
        params={params}
        parametro="resenas"
        etiqueta="Páginas de reseñas"
      />
    </>
  );
}
