// Fechas de comentarios y reseñas en español y en la zona de la tienda (research de 002).
const formato = new Intl.DateTimeFormat("es-ES", { dateStyle: "long", timeZone: "Europe/Madrid" });

/** «2026-12-01T10:00:00Z» → «1 de diciembre de 2026». */
export function formatearFecha(iso: string): string {
  return formato.format(new Date(iso));
}
