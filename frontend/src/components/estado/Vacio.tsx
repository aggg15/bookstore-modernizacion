import type { ReactNode } from "react";

export function Vacio({ children }: { children: ReactNode }) {
  return <p className="rounded border border-dashed border-borde p-4 text-texto-suave">{children}</p>;
}
