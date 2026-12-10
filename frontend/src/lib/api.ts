// Cliente de la API REST del backend.
// - En el servidor (componentes de servidor) llama directamente a API_URL (red interna de compose).
// - En el navegador usa rutas relativas /api, que el proxy inverso envía al backend.
// - Los errores llegan como application/problem+json (constitución V: sin trazas internas).

export interface ErrorDeCampo {
  campo: string;
  mensaje: string;
}

export interface Problema {
  type?: string;
  title?: string;
  status?: number;
  detail?: string;
  errores?: ErrorDeCampo[];
}

export class ErrorApi extends Error {
  constructor(
    readonly status: number,
    readonly problema: Problema,
  ) {
    super(problema.title ?? `Error ${status}`);
    this.name = "ErrorApi";
  }

  get noEncontrado() {
    return this.status === 404;
  }

  get sinSesion() {
    return this.status === 401;
  }
}

function urlBase(): string {
  if (typeof window === "undefined") {
    return process.env.API_URL ?? "http://localhost:8080";
  }
  return "";
}

/** Lee el token CSRF de la cookie que deja Spring Security (XSRF-TOKEN). */
function tokenCsrf(): string | undefined {
  if (typeof document === "undefined") return undefined;
  const fila = document.cookie.split("; ").find((c) => c.startsWith("XSRF-TOKEN="));
  return fila ? decodeURIComponent(fila.split("=")[1]) : undefined;
}

export async function pedirApi<T>(ruta: string, opciones: RequestInit = {}): Promise<T> {
  const metodo = (opciones.method ?? "GET").toUpperCase();
  const cabeceras = new Headers(opciones.headers);
  cabeceras.set("Accept", "application/json");
  if (opciones.body && !cabeceras.has("Content-Type")) cabeceras.set("Content-Type", "application/json");
  if (metodo !== "GET" && metodo !== "HEAD") {
    const csrf = tokenCsrf();
    if (csrf) cabeceras.set("X-XSRF-TOKEN", csrf);
  }

  const respuesta = await fetch(`${urlBase()}/api${ruta}`, {
    ...opciones,
    method: metodo,
    headers: cabeceras,
    credentials: "include",
  });

  if (!respuesta.ok) {
    let problema: Problema = { status: respuesta.status };
    try {
      problema = (await respuesta.json()) as Problema;
    } catch {
      // cuerpo vacío o no JSON: se queda el estado
    }
    throw new ErrorApi(respuesta.status, problema);
  }
  if (respuesta.status === 204) return undefined as T;
  return (await respuesta.json()) as T;
}
