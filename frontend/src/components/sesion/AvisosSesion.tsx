"use client";

import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import { tomarAvisos } from "@/lib/sesion";

/**
 * Avisos de lo que no se ha podido pasar del carrito de visitante al iniciar sesión (004 FR-007). Se leen
 * al llegar a cada página, así que se muestran una vez, en la página a la que se vuelve tras iniciar
 * sesión, y se anuncian con role=status.
 */
export function AvisosSesion() {
  const ruta = usePathname();
  const [avisos, setAvisos] = useState<string[]>([]);

  useEffect(() => {
    const temporizador = window.setTimeout(() => setAvisos(tomarAvisos()), 0);
    return () => window.clearTimeout(temporizador);
  }, [ruta]);

  // Solo cuando hay avisos: una región vacía siempre presente sería otro «status» en cada página.
  if (avisos.length === 0) return null;
  return (
    <div role="status" className="mb-4 rounded border border-borde bg-marca-fondo p-3">
      <p className="font-medium">No todo el carrito ha cabido en el de tu cuenta:</p>
      <ul className="list-disc pl-5">
        {avisos.map((a) => (
          <li key={a}>{a}</li>
        ))}
      </ul>
    </div>
  );
}
