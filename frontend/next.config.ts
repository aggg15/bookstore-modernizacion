import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  // Imagen de contenedor mínima (compose): copia solo lo necesario para `node server.js`.
  output: "standalone",
  cacheComponents: true,
  partialPrefetching: true,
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
