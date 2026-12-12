import Link from "next/link";
import { IndicadorCarrito } from "@/components/carrito/IndicadorCarrito";
import { EstadoSesion } from "@/components/sesion/EstadoSesion";

const enlaces = [
  { href: "/", texto: "Inicio" },
  { href: "/buscar", texto: "Buscar" },
] as const;

export function Cabecera() {
  return (
    <header className="border-b border-borde bg-marca-fondo">
      <div className="contenedor flex flex-wrap items-center justify-between gap-3 py-3">
        <Link href="/" className="text-xl font-bold text-marca">
          BookStore
        </Link>
        <nav aria-label="Principal">
          <ul className="flex flex-wrap gap-x-4 gap-y-2">
            {enlaces.map((e) => (
              <li key={e.href}>
                <Link href={e.href} className="inline-block min-h-6 py-1 text-marca underline-offset-4 hover:underline">
                  {e.texto}
                </Link>
              </li>
            ))}
            <IndicadorCarrito />
            <EstadoSesion />
          </ul>
        </nav>
      </div>
    </header>
  );
}
