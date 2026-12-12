"use client";

import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { textoDeError } from "@/lib/carrito";
import { cerrarSesion, type EstadoSesion as Estado, EVENTO_SESION, obtenerSesion } from "@/lib/sesion";

const enlace = "inline-block min-h-6 py-1 text-marca underline-offset-4 hover:underline";

/**
 * Elementos de lista de la cabecera con el estado de la sesión (004 FR-005, FR-009): «Iniciar sesión»,
 * que vuelve a la página actual, o «Hola, …» y «Cerrar sesión». Si la API no responde (el doble de #22
 * no tiene /api/sesion), no muestra nada.
 */
export function EstadoSesion() {
  const ruta = usePathname();
  const router = useRouter();
  const [estado, setEstado] = useState<Estado | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let vigente = true;
    obtenerSesion().then(
      (e) => vigente && setEstado(e),
      () => undefined,
    );
    const alCambiar = (e: Event) => setEstado((e as CustomEvent<Estado>).detail);
    window.addEventListener(EVENTO_SESION, alCambiar);
    return () => {
      vigente = false;
      window.removeEventListener(EVENTO_SESION, alCambiar);
    };
  }, []);

  if (!estado) return null;

  if (!estado.usuario) {
    if (ruta.startsWith("/iniciar-sesion")) return null;
    return (
      <li>
        <Link href={`/iniciar-sesion?volver=${encodeURIComponent(ruta)}`} className={enlace}>
          Iniciar sesión
        </Link>
      </li>
    );
  }

  async function salir() {
    setError(null);
    try {
      await cerrarSesion();
      router.refresh();
    } catch (e) {
      setError(textoDeError(e));
    }
  }

  return (
    <>
      <li className="py-1">Hola, {estado.usuario}</li>
      <li>
        <button type="button" onClick={salir} className={`${enlace} cursor-pointer`}>
          Cerrar sesión
        </button>
        {error && (
          <span role="alert" className="ml-2 text-sm text-error">
            {error}
          </span>
        )}
      </li>
    </>
  );
}
