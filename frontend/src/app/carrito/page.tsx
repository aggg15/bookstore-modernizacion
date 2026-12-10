import type { Metadata } from "next";
import { CarritoPagina } from "@/components/carrito/CarritoPagina";

// La cookie CARRITO es HttpOnly: el carrito se pide desde el navegador (research R9 de 003).
export const metadata: Metadata = {
  title: "Mi carrito",
  robots: { index: false },
};

export default function PaginaCarrito() {
  return (
    <>
      <h1 className="text-2xl font-bold">Mi carrito</h1>
      <CarritoPagina />
    </>
  );
}
