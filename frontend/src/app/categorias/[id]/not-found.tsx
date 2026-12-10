import Link from "next/link";

export default function CategoriaNoEncontrada() {
  return (
    <section aria-labelledby="titulo-categoria-no-encontrada">
      <h1 id="titulo-categoria-no-encontrada" className="text-2xl font-bold">
        Categoría no encontrada
      </h1>
      <p className="mt-2">La categoría que buscas no existe o ya no está disponible.</p>
      <Link href="/" className="mt-4 inline-block text-marca underline">
        Volver a la portada
      </Link>
    </section>
  );
}
