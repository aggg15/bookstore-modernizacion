"use client";

import { MensajeError } from "@/components/estado/MensajeError";

export default function Error({ retry }: { error: Error & { digest?: string }; retry: () => void }) {
  return (
    <MensajeError titulo="No se ha podido cargar la página">
      <p>Puede ser un problema temporal.</p>
      <button type="button" onClick={() => retry()} className="mt-3 rounded bg-marca px-4 py-2 text-white">
        Reintentar
      </button>
    </MensajeError>
  );
}
