"use client";

import { useCallback, useEffect, useState } from "react";
import { Cargando } from "@/components/estado/Cargando";
import { MensajeError } from "@/components/estado/MensajeError";
import { type Carrito, obtenerCarrito, textoDeError } from "@/lib/carrito";
import { ResumenCarrito } from "./ResumenCarrito";
import { TablaCarrito } from "./TablaCarrito";

type Estado = { tipo: "cargando" } | { tipo: "error"; mensaje: string } | { tipo: "listo"; carrito: Carrito };

/** Carga el carrito desde el navegador y pinta siempre el que devuelve el servidor (003 FR-008). */
export function CarritoPagina() {
  const [estado, setEstado] = useState<Estado>({ tipo: "cargando" });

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
    void pedir().then((nuevo) => vigente && setEstado(nuevo));
    return () => {
      vigente = false;
    };
  }, [pedir]);

  const cargar = useCallback(async () => {
    setEstado({ tipo: "cargando" });
    setEstado(await pedir());
  }, [pedir]);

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
      <TablaCarrito carrito={carrito} />
      <ResumenCarrito total={carrito.total} unidades={carrito.unidades} />
    </>
  );
}
