import Link from "next/link";

/**
 * Navegación entre páginas con dirección propia (FR-019). `pagina` es el índice de la API (desde 0);
 * los enlaces usan ?pagina=N desde 1. `parametro` y `etiqueta` permiten dos paginaciones en la misma
 * página (comentarios y reseñas de la ficha, 002).
 */
export function Paginacion({
  pagina,
  totalPaginas,
  ruta,
  params = {},
  parametro = "pagina",
  etiqueta = "Paginación",
}: {
  pagina: number;
  totalPaginas: number;
  ruta: string;
  params?: Record<string, string>;
  parametro?: string;
  etiqueta?: string;
}) {
  if (totalPaginas <= 1) return null;
  const href = (indice: number) => {
    const q = new URLSearchParams(params);
    q.delete(parametro);
    if (indice > 0) q.set(parametro, String(indice + 1));
    const s = q.toString();
    return s ? `${ruta}?${s}` : ruta;
  };
  const clase = "inline-flex min-h-11 min-w-11 items-center justify-center rounded border border-borde px-3";
  return (
    <nav aria-label={etiqueta} className="mt-6">
      <ul className="flex flex-wrap items-center gap-2">
        {pagina > 0 && (
          <li>
            <Link href={href(pagina - 1)} className={clase} rel="prev">
              Anterior
            </Link>
          </li>
        )}
        {Array.from({ length: totalPaginas }, (_, i) => (
          <li key={i}>
            {i === pagina ? (
              <span aria-current="page" className={`${clase} bg-marca font-semibold text-white`}>
                <span className="sr-only">Página </span>
                {i + 1}
              </span>
            ) : (
              <Link href={href(i)} className={clase}>
                <span className="sr-only">Página </span>
                {i + 1}
              </Link>
            )}
          </li>
        ))}
        {pagina < totalPaginas - 1 && (
          <li>
            <Link href={href(pagina + 1)} className={clase} rel="next">
              Siguiente
            </Link>
          </li>
        )}
      </ul>
    </nav>
  );
}
