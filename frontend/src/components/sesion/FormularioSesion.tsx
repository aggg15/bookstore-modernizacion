"use client";

import { useRouter } from "next/navigation";
import { type FormEvent, useRef, useState } from "react";
import { textoDeError } from "@/lib/carrito";
import { destinoSeguro, guardarAvisos, iniciarSesion } from "@/lib/sesion";

/**
 * Formulario de inicio de sesión (004 FR-005, FR-013). Mientras espera, el botón se desactiva; el error
 * se anuncia con role=alert. Al entrar guarda los avisos de la combinación (FR-007) y vuelve a la página
 * de origen, si es de la tienda.
 */
export function FormularioSesion({ volver }: { volver?: string }) {
  const router = useRouter();
  const [usuario, setUsuario] = useState("");
  const [contrasena, setContrasena] = useState("");
  const [error, setError] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);
  const ocupado = useRef(false);

  async function enviar(e: FormEvent) {
    e.preventDefault();
    if (ocupado.current) return;
    ocupado.current = true;
    setEnviando(true);
    setError(null);
    try {
      const r = await iniciarSesion(usuario.trim(), contrasena);
      guardarAvisos(r.avisos);
      router.push(destinoSeguro(volver));
      router.refresh();
    } catch (err) {
      setError(textoDeError(err));
      setContrasena("");
      ocupado.current = false;
      setEnviando(false);
    }
  }

  const campo =
    "mt-1 block w-full rounded border border-borde px-3 py-2 focus:outline-2 focus:outline-offset-2 focus:outline-marca";
  return (
    <form onSubmit={enviar} className="max-w-sm space-y-4">
      <div>
        <label htmlFor="usuario" className="block font-medium">
          Usuario
        </label>
        <input
          id="usuario"
          name="usuario"
          autoComplete="username"
          required
          maxLength={50}
          value={usuario}
          onChange={(e) => setUsuario(e.target.value)}
          className={campo}
        />
      </div>
      <div>
        <label htmlFor="contrasena" className="block font-medium">
          Contraseña
        </label>
        <input
          id="contrasena"
          name="contrasena"
          type="password"
          autoComplete="current-password"
          required
          maxLength={100}
          value={contrasena}
          onChange={(e) => setContrasena(e.target.value)}
          className={campo}
        />
      </div>
      {error && (
        <p role="alert" className="rounded border border-error p-3 text-error">
          {error}
        </p>
      )}
      <button
        type="submit"
        disabled={enviando}
        className="min-h-11 rounded bg-marca px-4 py-2 font-medium text-white disabled:opacity-60"
      >
        Iniciar sesión
      </button>
    </form>
  );
}
