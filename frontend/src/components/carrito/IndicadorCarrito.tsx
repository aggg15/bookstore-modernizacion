"use client";

import Link from "next/link";
import { useEffect, useState } from "react";
import { type Carrito, EVENTO_CARRITO, obtenerCarrito } from "@/lib/carrito";

/**
 * Elemento de lista con «Mi carrito (N)» en la cabecera, solo si hay líneas (RULE-029, 003 FR-017). N son las unidades.
 * Al montarse pide el carrito, lo que además deja la cookie CARRITO y el token CSRF para la primera
 * alta. Si la petición falla no muestra nada: con el doble de la API de #22 no existe /api/carrito.
 */
export function IndicadorCarrito() {
  const [unidades, setUnidades] = useState(0);

  useEffect(() => {
    let vigente = true;
    obtenerCarrito().then(
      (c) => vigente && setUnidades(c.unidades),
      () => undefined,
    );
    const alCambiar = (e: Event) => setUnidades((e as CustomEvent<Carrito>).detail.unidades);
    window.addEventListener(EVENTO_CARRITO, alCambiar);
    return () => {
      vigente = false;
      window.removeEventListener(EVENTO_CARRITO, alCambiar);
    };
  }, []);

  if (unidades <= 0) return null;
  const articulos = `${unidades} ${unidades === 1 ? "artículo" : "artículos"}`;
  return (
    <li>
      <Link
        href="/carrito"
        aria-label={`Mi carrito, ${articulos}`}
        className="inline-block min-h-6 py-1 font-medium text-marca underline-offset-4 hover:underline"
      >
        Mi carrito ({unidades})
      </Link>
    </li>
  );
}
