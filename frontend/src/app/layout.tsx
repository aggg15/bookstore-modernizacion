import type { Metadata } from "next";
import "./globals.css";
import { Cabecera } from "@/components/maqueta/Cabecera";
import { Pie } from "@/components/maqueta/Pie";
import { TituloEstable } from "@/components/maqueta/TituloEstable";
import { AvisosSesion } from "@/components/sesion/AvisosSesion";

export const metadata: Metadata = {
  title: { default: "BookStore", template: "%s · BookStore" },
  description: "Catálogo de libros y carrito de BookStore",
};

export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html lang="es" className="h-full antialiased">
      <body className="flex min-h-full flex-col">
        <TituloEstable />
        <a href="#contenido" className="enlace-saltar">
          Saltar al contenido
        </a>
        <Cabecera />
        <main id="contenido" tabIndex={-1} className="contenedor flex-1 py-6 focus:outline-none">
          <AvisosSesion />
          {children}
        </main>
        <Pie />
      </body>
    </html>
  );
}
