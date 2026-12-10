export function Cargando({ texto = "Cargando…" }: { texto?: string }) {
  return (
    <div role="status" aria-live="polite" className="flex items-center gap-3 py-8 text-texto-suave">
      <span aria-hidden="true" className="size-5 animate-spin rounded-full border-2 border-borde border-t-marca" />
      <span>{texto}</span>
    </div>
  );
}
