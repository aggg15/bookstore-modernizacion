import type { ReactNode } from "react";

export function MensajeError({ titulo = "Algo ha fallado", children }: { titulo?: string; children?: ReactNode }) {
  return (
    <div role="alert" className="rounded border border-error p-4">
      <h2 className="font-semibold text-error">{titulo}</h2>
      {children && <div className="mt-2">{children}</div>}
    </div>
  );
}
