import { Suspense } from "react";
import { ArbolCategorias } from "@/components/catalogo/ArbolCategorias";
import { Buscador } from "@/components/catalogo/Buscador";
import { ListaLibros } from "@/components/catalogo/ListaLibros";
import { Cargando } from "@/components/estado/Cargando";
import { listarCategorias, listarDestacados } from "@/lib/catalogo";

// Los datos vienen de la API en cada petición (no se generan al construir la imagen).
export const dynamic = "force-dynamic";

export default async function Inicio() {
  const categorias = await listarCategorias();
  return (
    <div className="space-y-8">
      <h1 className="text-2xl font-bold">BookStore</h1>
      <Buscador />
      <section aria-labelledby="titulo-categorias">
        <h2 id="titulo-categorias" className="mb-3 text-xl font-semibold">
          Categorías
        </h2>
        <ArbolCategorias categorias={categorias} />
      </section>
      <Suspense fallback={<Cargando texto="Cargando los libros destacados…" />}>
        <Destacados />
      </Suspense>
    </div>
  );
}

/** Bloque de destacados; no se muestra si no hay ninguno (FR-002, RULE-028). */
async function Destacados() {
  const destacados = await listarDestacados();
  if (destacados.length === 0) return null;
  return (
    <section aria-labelledby="titulo-destacados">
      <h2 id="titulo-destacados" className="mb-3 text-xl font-semibold">
        Libros destacados
      </h2>
      <ListaLibros libros={destacados} etiqueta="Libros destacados" />
    </section>
  );
}
