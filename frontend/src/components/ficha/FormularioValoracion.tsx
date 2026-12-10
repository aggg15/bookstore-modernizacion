"use client";

import { useRouter } from "next/navigation";
import { type FormEvent, useId, useRef, useState } from "react";
import { textoDeError } from "@/lib/carrito";
import { valorarLibro } from "@/lib/ficha";

const VALORES = [1, 2, 3, 4, 5] as const;
const unDecimal = new Intl.NumberFormat("es-ES", { minimumFractionDigits: 1, maximumFractionDigits: 1 });

/**
 * Valorar el libro de 1 a 5 (002 FR-019, FR-020; RULE-011, RULE-006). Un voto por cliente: volver a
 * valorar lo sustituye. Tras guardarlo se anuncia la media nueva y se recarga la ficha.
 */
export function FormularioValoracion({ libroId }: { libroId: number }) {
  const id = useId();
  const router = useRouter();
  const [valor, setValor] = useState<number | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [aviso, setAviso] = useState("");
  const [enviando, setEnviando] = useState(false);
  const ocupado = useRef(false);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    setAviso("");
    if (valor === null) {
      setError("Elige una valoración de 1 a 5.");
      return;
    }
    if (ocupado.current) return;
    ocupado.current = true;
    setEnviando(true);
    setError(null);
    try {
      const v = await valorarLibro(libroId, valor);
      const votos = v.votos === 1 ? "1 voto" : `${v.votos} votos`;
      setAviso(`Valoración guardada: media ${unDecimal.format(Number(v.media))} de 5 con ${votos}.`);
      router.refresh();
    } catch (err) {
      setError(textoDeError(err));
    } finally {
      ocupado.current = false;
      setEnviando(false);
    }
  }

  return (
    <form onSubmit={enviar} noValidate className="space-y-2">
      <fieldset aria-describedby={error ? `${id}-error` : undefined}>
        <legend className="font-medium">Tu valoración</legend>
        <div className="mt-1 flex flex-wrap gap-2">
          {VALORES.map((n) => (
            <label
              key={n}
              className="flex min-h-11 min-w-11 cursor-pointer items-center justify-center gap-1 rounded border border-borde px-3 has-[:checked]:border-marca has-[:checked]:bg-marca-fondo"
            >
              <input
                type="radio"
                name={`${id}-valor`}
                value={n}
                checked={valor === n}
                onChange={() => setValor(n)}
                className="accent-marca"
              />
              {n}
            </label>
          ))}
        </div>
      </fieldset>
      {error && (
        <p id={`${id}-error`} role="alert" className="text-sm text-error">
          {error}
        </p>
      )}
      <div className="flex flex-wrap items-center gap-3">
        <button
          type="submit"
          disabled={enviando}
          className="min-h-11 rounded bg-marca px-4 py-2 font-medium text-white disabled:opacity-60"
        >
          Valorar
        </button>
        <p role="status" className="text-sm">
          {aviso}
        </p>
      </div>
    </form>
  );
}
