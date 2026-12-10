// En la dirección la página empieza en 1; en la API, en 0 (R11 de 001).

/** Convierte `?pagina=N` (desde 1) en el índice de la API (desde 0). Valores no válidos → 0. */
export function paginaDeLaUrl(valor: string | string[] | undefined): number {
  const texto = Array.isArray(valor) ? valor[0] : valor;
  if (!texto || !/^\d+$/.test(texto)) return 0;
  const n = Number(texto);
  return n >= 1 ? n - 1 : 0;
}

/** Primer valor de un parámetro de búsqueda. */
export function textoDeLaUrl(valor: string | string[] | undefined): string {
  return (Array.isArray(valor) ? valor[0] : valor) ?? "";
}
