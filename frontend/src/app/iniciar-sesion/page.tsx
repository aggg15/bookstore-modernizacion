import type { Metadata } from "next";
import { FormularioSesion } from "@/components/sesion/FormularioSesion";

export const metadata: Metadata = {
  title: "Iniciar sesión",
  robots: { index: false },
};

/** Inicio de sesión con las cuentas de prueba (004 FR-005, D17). No hay alta de cuentas: es de Identidad. */
export default async function PaginaIniciarSesion({ searchParams }: PageProps<"/iniciar-sesion">) {
  const { volver } = await searchParams;
  return (
    <div className="space-y-4">
      <h1 className="text-2xl font-bold">Iniciar sesión</h1>
      <p className="max-w-prose text-texto-suave">
        Al iniciar sesión, lo que tengas en el carrito se suma al carrito de tu cuenta, que verás en cualquier
        navegador. Solo existen las cuentas de prueba de la tienda: no se pueden crear cuentas nuevas.
      </p>
      <FormularioSesion volver={typeof volver === "string" ? volver : undefined} />
    </div>
  );
}
