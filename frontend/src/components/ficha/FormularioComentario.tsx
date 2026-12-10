"use client";

import { useRouter } from "next/navigation";
import { type FormEvent, useId, useRef, useState } from "react";
import { textoDeError } from "@/lib/carrito";
import { publicarComentario } from "@/lib/ficha";

const MAXIMO = 10_000;

/**
 * Publicar un comentario (002 FR-017, RULE-012). El texto no puede estar vacío ni pasar de 10.000
 * caracteres; el servidor lo vuelve a comprobar y pone la fecha. Tras publicarlo se recarga la ficha.
 */
export function FormularioComentario({ libroId }: { libroId: number }) {
  const id = useId();
  const router = useRouter();
  const [texto, setTexto] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [hecho, setHecho] = useState(false);
  const [enviando, setEnviando] = useState(false);
  const ocupado = useRef(false);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    setHecho(false);
    if (!texto.trim()) {
      setError("Escribe un comentario de 1 a 10.000 caracteres.");
      return;
    }
    if (ocupado.current) return;
    ocupado.current = true;
    setEnviando(true);
    setError(null);
    try {
      await publicarComentario(libroId, texto);
      setTexto("");
      setHecho(true);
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
      <label htmlFor={`${id}-texto`} className="block font-medium">
        Tu comentario
      </label>
      <textarea
        id={`${id}-texto`}
        required
        maxLength={MAXIMO}
        rows={4}
        value={texto}
        onChange={(e) => setTexto(e.target.value)}
        aria-invalid={error ? true : undefined}
        aria-describedby={error ? `${id}-error` : undefined}
        className="block w-full rounded border border-borde px-3 py-2 focus:outline-2 focus:outline-offset-2 focus:outline-marca"
      />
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
          Publicar comentario
        </button>
        <p role="status" className="text-sm">
          {hecho ? "Comentario publicado." : ""}
        </p>
      </div>
    </form>
  );
}
