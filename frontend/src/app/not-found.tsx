import Link from "next/link";

export default function NotFound() {
  return (
    <section aria-labelledby="titulo-no-encontrado">
      <h1 id="titulo-no-encontrado" className="text-2xl font-bold">
        Página no encontrada
      </h1>
      <p className="mt-2">Lo que buscas no existe o ya no está disponible.</p>
      <Link href="/" className="mt-4 inline-block text-marca underline">
        Volver al inicio
      </Link>
    </section>
  );
}
