import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // Imagen de contenedor mínima (compose): copia solo lo necesario para `node server.js`.
  output: "standalone",
  // Sin Cache Components: así una categoría o un libro inexistente responden con un 404 real (se
  // comprueba antes de empezar a enviar la página). Los listados usan <Suspense> para su estado de carga.
  turbopack: {
    rules: {
      "*.css": {
        loaders: ["@tailwindcss/turbopack"],
        as: "*.css",
      },
    },
  },
};

export default nextConfig;
