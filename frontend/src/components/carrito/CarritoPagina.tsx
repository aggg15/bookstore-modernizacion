"use client";

import { useCallback, useEffect, useRef, useState } from "react";
import { Cargando } from "@/components/estado/Cargando";
import { MensajeError } from "@/components/estado/MensajeError";
import { Vacio } from "@/components/estado/Vacio";
import Link from "next/link";
import { ErrorApi } from "@/lib/api";
import { type Carrito, obtenerCarrito, textoDeError } from "@/lib/carrito";
import { EVENTO_SESION } from "@/lib/sesion";
import type { Operar } from "./LineaCarrito";
import { ResumenCarrito } from "./ResumenCarrito";
import { TablaCarrito } from "./TablaCarrito";

type Estado = { tipo: "cargando" } | { tipo: "error"; mensaje: string } | { tipo: "listo"; carrito: Carrito };

/** Carga el carrito desde el navegador y pinta siempre el que devuelve el servidor (003 FR-008). */
export function CarritoPagina() {
  const [estado, setEstado] = useState<Estado>({ tipo: "cargando" });
  const [aviso, setAviso] = useState<string | null>(null);
  const ocupado = useRef(false);

  const pedir = useCallback(
    () =>
      obtenerCarrito().then(
        (carrito): Estado => ({ tipo: "listo", carrito }),
        (error): Estado => ({ tipo: "error", mensaje: textoDeError(error) }),
      ),
    [],
  );

  useEffect(() => {
    let vigente = true;
    const recargar = () => void pedir().then((nuevo) => vigente && setEstado(nuevo));
    recargar();
    // Al iniciar o cerrar sesión cambia el dueño del carrito (004): se vuelve a pedir.
    window.addEventListener(EVENTO_SESION, recargar);
    return () => {
      vigente = false;
      window.removeEventListener(EVENTO_SESION, recargar);
    };
  }, [pedir]);

  const cargar = useCallback(async () => {
    setEstado({ tipo: "cargando" });
    setEstado(await pedir());
  }, [pedir]);

  /** Una operación cada vez; si falla, se avisa y se sigue mostrando el último carrito guardado. */
  const operar: Operar = useCallback(
    async (accion) => {
      if (ocupado.current) return false;
      ocupado.current = true;
      try {
        const carrito = await accion();
        setEstado({ tipo: "listo", carrito });
        setAviso(null);
        return true;
      } catch (error) {
        setAviso(textoDeError(error));
        // La línea ya no está (otra pestaña): se vuelve a pedir el carrito actual.
        if (error instanceof ErrorApi && error.status === 404) {
          const nuevo = await pedir();
          if (nuevo.tipo === "listo") setEstado(nuevo);
        }
        return false;
      } finally {
        ocupado.current = false;
      }
    },
    [pedir],
  );

  if (estado.tipo === "cargando") return <Cargando texto="Cargando tu carrito…" />;
  if (estado.tipo === "error") {
    return (
      <div className="mt-4">
        <MensajeError titulo="No se ha podido cargar tu carrito">
          <p>{estado.mensaje}</p>
          <button type="button" onClick={() => void cargar()} className="mt-3 min-h-11 rounded bg-marca px-4 font-medium text-white">
            Reintentar
          </button>
        </MensajeError>
      </div>
    );
  }

  const { carrito } = estado;
  return (
    <>
      {aviso && (
        <p role="alert" className="mt-4 rounded border border-error p-3 text-error">
          {aviso}
        </p>
      )}
      {carrito.lineas.length > 0 ? (
        <TablaCarrito carrito={carrito} operar={operar} />
      ) : (
        <div className="mt-4">
          <Vacio>
            Tu carrito está vacío.{" "}
            <Link href="/" className="font-medium text-marca underline">
              Ver el catálogo
            </Link>
          </Vacio>
        </div>
      )}
      <ResumenCarrito total={carrito.total} unidades={carrito.unidades} />
    </>
  );
}
