import type { ConsultorActivo } from "@/types/evaluacion";

/**
 * URL base de la API Spring Boot (`capital-humano`).
 * Por defecto apunta a http://localhost:8080; configurable vía `NEXT_PUBLIC_API_URL`.
 */
export const API_BASE_URL = (
  process.env.NEXT_PUBLIC_API_URL || "http://localhost:8080"
).replace(/\/+$/, "");

/**
 * Consultor activo temporal hasta integrar autenticación real.
 * El backend normaliza `X-Usuario-Ldap` a mayúsculas antes de consultar la BD.
 */
export const CONSULTOR_ACTIVO: ConsultorActivo = {
  idLdap: (process.env.NEXT_PUBLIC_CONSULTOR_LDAP || "MGONZALEZ")
    .trim()
    .toUpperCase(),
  nombreCompleto:
    process.env.NEXT_PUBLIC_CONSULTOR_NOMBRE || "Mariana González",
  rol: process.env.NEXT_PUBLIC_CONSULTOR_ROL || "Consultor RRHH",
};

/**
 * Error tipado devuelto por la API de negocio (ProblemDetail RFC 9457 de `GlobalExceptionHandler`).
 */
export class ApiNegocioError extends Error {
  status: number;
  codigo?: string;
  errores?: string[];
  detalles?: string[];

  constructor(params: {
    status: number;
    mensaje: string;
    codigo?: string;
    errores?: string[];
    detalles?: string[];
  }) {
    super(params.mensaje);
    this.name = "ApiNegocioError";
    this.status = params.status;
    this.codigo = params.codigo;
    this.errores = params.errores;
    this.detalles = params.detalles;
  }
}

/**
 * Devuelve los headers de identificación del consultor esperados por los controllers
 * (`X-Usuario-Ldap`) combinados con headers adicionales opcionales.
 */
export function getConsultorHeaders(
  extraHeaders?: Record<string, string>
): Record<string, string> {
  return {
    "X-Usuario-Ldap": CONSULTOR_ACTIVO.idLdap,
    ...extraHeaders,
  };
}

/**
 * Ejecuta una petición HTTP con `fetch` traduciendo fallos de red/conexión a un
 * mensaje legible en español.
 */
export async function ejecutarFetch(
  input: string,
  init?: RequestInit
): Promise<Response> {
  try {
    return await fetch(input, init);
  } catch {
    throw new Error(
      "No se pudo conectar con el servidor. Verificá que el backend esté en ejecución."
    );
  }
}

/**
 * Parsea una respuesta HTTP de error en formato RFC 9457 (`ProblemDetail` de Spring Boot /
 * `GlobalExceptionHandler`) o JSON genérico hacia {@link ApiNegocioError}.
 */
export async function parseApiError(
  res: Response,
  fallbackMsg: string
): Promise<ApiNegocioError> {
  try {
    const body = (await res.json()) as {
      detail?: string;
      title?: string;
      codigo?: string;
      mensaje?: string;
      message?: string;
      errores?: string[];
      detalles?: string[];
    };

    const mensaje =
      body.detail || body.mensaje || body.message || body.title || fallbackMsg;

    return new ApiNegocioError({
      status: res.status,
      codigo: body.codigo,
      mensaje,
      errores: Array.isArray(body.errores) ? body.errores : undefined,
      detalles: Array.isArray(body.detalles) ? body.detalles : undefined,
    });
  } catch {
    return new ApiNegocioError({
      status: res.status,
      mensaje: fallbackMsg,
    });
  }
}
