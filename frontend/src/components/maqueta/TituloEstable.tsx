"use client";

import { useEffect } from "react";

/**
 * Evita que el documento se quede sin título durante las transiciones del cliente (WCAG 2.4.2, #34).
 *
 * Con `router.push` (volver del inicio de sesión) y `router.refresh` (tras comentar o valorar), Next
 * quita el `<title>` de la página anterior y pone el nuevo en otro commit, cuando `generateMetadata`
 * termina. Entre los dos, `document.title` queda vacío. Si el `<head>` se queda sin `<title>`, aquí se
 * pone uno provisional con el último título, y se quita en cuanto llega el de la página. El observador
 * actúa en la misma microtarea, antes de que un lector de pantalla o axe puedan leer el hueco.
 */
export function TituloEstable() {
  useEffect(() => {
    let ultimo = document.title;
    const observador = new MutationObserver(() => {
      const provisional = document.head.querySelector("title[data-provisional]");
      if (document.head.querySelector("title:not([data-provisional])")) {
        provisional?.remove();
        if (document.title.trim()) ultimo = document.title;
      } else if (!provisional && ultimo.trim()) {
        const t = document.createElement("title");
        t.dataset.provisional = "";
        t.textContent = ultimo;
        document.head.appendChild(t);
      }
    });
    observador.observe(document.head, { childList: true, subtree: true, characterData: true });
    return () => observador.disconnect();
  }, []);
  return null;
}
