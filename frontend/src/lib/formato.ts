// Formato de importes y porcentajes en español (RULE-026, research R2 de 002).
// El backend envía los importes como cadenas decimales con dos decimales («26.67»): aquí solo se
// presentan, nunca se recalculan.

const moneda = new Intl.NumberFormat("es-ES", {
  style: "currency",
  currency: "EUR",
  minimumFractionDigits: 2,
  maximumFractionDigits: 2,
  // En es-ES los números de 4 cifras no llevan separador de miles si no se fuerza.
  useGrouping: "always",
});

const porcentaje = new Intl.NumberFormat("es-ES", {
  minimumFractionDigits: 0,
  maximumFractionDigits: 2,
  useGrouping: "always",
});

function aNumero(valor: string): number {
  if (!/^-?\d+(\.\d+)?$/.test(valor)) throw new Error(`Importe no válido: ${valor}`);
  return Number(valor);
}

/** «26.67» → «26,67 €»; «1234.50» → «1.234,50 €». Usa espacio duro antes del símbolo. */
export function formatearImporte(valor: string): string {
  return moneda.format(aNumero(valor));
}

/** «11.10» → «11,1 %»; «56.50» → «56,5 %»; «0.00» → «0 %». */
export function formatearPorcentaje(valor: string): string {
  return `${porcentaje.format(aNumero(valor))} %`;
}
