"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { type EstadoSesion, EVENTO_SESION, obtenerSesion } from "@/lib/sesion";
import { FormularioComentario } from "./FormularioComentario";
import { FormularioValoracion } from "./FormularioValoracion";

/**
 * Comentar y valorar en la ficha (002 historia 3). La cookie de sesión es HttpOnly, así que se pregunta
 * a la API desde el navegador. Un visitante ve la invitación a iniciar sesión, que vuelve a esta ficha
 * (FR-016); el servidor rechaza de todos modos cualquier escritura sin sesión (RULE-010).
 */
export function ParticipacionLibro({ libroId }: { libroId: number }) {
  const [estado, setEstado] = useState<EstadoSesion | null>(null);

  useEffect(() => {
    let vigente = true;
    obtenerSesion().then(
      (e) => vigente && setEstado(e),
      () => undefined,
    );
    const alCambiar = (e: Event) => setEstado((e as CustomEvent<EstadoSesion>).detail);
    window.addEventListener(EVENTO_SESION, alCambiar);
    return () => {
      vigente = false;
      window.removeEventListener(EVENTO_SESION, alCambiar);
    };
  }, []);

  if (!estado) return null;
  if (!estado.usuario) {
    return (
      <p>
        <Link
          href={`/iniciar-sesion?volver=${encodeURIComponent(`/libros/${libroId}`)}`}
          className="font-medium text-marca underline"
        >
          Inicia sesión para comentar o valorar
        </Link>
      </p>
    );
  }
  return (
    <div className="grid gap-6 md:grid-cols-2">
      <FormularioValoracion libroId={libroId} />
      <FormularioComentario libroId={libroId} />
    </div>
  );
}
