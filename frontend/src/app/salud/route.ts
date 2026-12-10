// Comprobación de salud del frontend para el HEALTHCHECK y compose.yaml (T042). No llama a la API:
// el estado del backend lo comprueba su propio /actuator/health.
export const dynamic = "force-dynamic";

export function GET() {
  return Response.json({ estado: "ok" }, { headers: { "Cache-Control": "no-store" } });
}
