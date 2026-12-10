import type { Valoracion as ValoracionLibro } from "@/lib/ficha";

const unDecimal = new Intl.NumberFormat("es-ES", { minimumFractionDigits: 1, maximumFractionDigits: 1 });

/** Valoración media de solo lectura (FR-020, RULE-006): «Sin valoraciones» o media con un decimal. */
export function Valoracion({ valoracion }: { valoracion: ValoracionLibro }) {
  if (valoracion.media === null || valoracion.votos === 0) {
    return <p className="text-sm text-texto-suave">Sin valoraciones</p>;
  }
  const votos = valoracion.votos === 1 ? "1 voto" : `${valoracion.votos} votos`;
  return (
    <p className="text-sm">
      <span className="font-semibold">{unDecimal.format(Number(valoracion.media))}</span> de 5 · {votos}
    </p>
  );
}
