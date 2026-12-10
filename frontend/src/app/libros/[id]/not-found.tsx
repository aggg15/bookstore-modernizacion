import Link from "next/link";

export default function LibroNoEncontrado() {
  return (
    <section aria-labelledby="titulo-libro-no-encontrado">
      <h1 id="titulo-libro-no-encontrado" className="text-2xl font-bold">
        Libro no encontrado
      </h1>
      <p className="mt-2">El libro que buscas no existe o ya no está disponible.</p>
      <Link href="/" className="mt-4 inline-block text-marca underline">
        Volver a la portada
      </Link>
    </section>
  );
}
