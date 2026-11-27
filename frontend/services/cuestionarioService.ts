import {
  API_BASE_URL,
  ApiNegocioError,
  ejecutarFetch,
  parseApiError,
} from "@/lib/apiClient";
import type {
  BloquePreguntasDTO,
  CuestionarioCerradoDTO,
  EstadoSesionCuestionarioDTO,
  RespuestaDTO,
  ResultadoEnvioBloqueDTO,
} from "@/types/cuestionario";

/**
 * Error especializado cuando el servidor responde HTTP 403 con el detalle
 * completo del cierre de un cuestionario (`CuestionarioCerradoException`).
 */
export class CuestionarioCerradoApiError extends ApiNegocioError {
  cierre: CuestionarioCerradoDTO;

  constructor(params: {
    status: number;
    mensaje: string;
    codigo?: string;
    cierre: CuestionarioCerradoDTO;
  }) {
    super({
      status: params.status,
      mensaje: params.mensaje,
      codigo: params.codigo,
    });
    this.name = "CuestionarioCerradoApiError";
    this.cierre = params.cierre;
  }
}

async function parseCuestionarioError(
  res: Response,
  fallbackMsg: string
): Promise<ApiNegocioError> {
  if (res.status === 403) {
    try {
      const cloned = res.clone();
      const body = (await cloned.json()) as {
        detail?: string;
        title?: string;
        codigo?: string;
        cierre?: CuestionarioCerradoDTO;
      };
      if (body.cierre) {
        return new CuestionarioCerradoApiError({
          status: res.status,
          codigo: body.codigo,
          mensaje: body.detail || body.cierre.mensaje || fallbackMsg,
          cierre: body.cierre,
        });
      }
    } catch {
      // Si el 403 no trae JSON con `cierre`, cae al parser general.
    }
  }
  return parseApiError(res, fallbackMsg);
}

/**
 * GET /cuestionarios/{id}/estado-sesion
 * Evalúa el estado actual de un cuestionario sin consumir ingresos.
 */
export async function evaluarEstadoSesion(
  cuestionarioId: number
): Promise<EstadoSesionCuestionarioDTO> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/cuestionarios/${cuestionarioId}/estado-sesion`,
    {
      method: "GET",
      cache: "no-store",
    }
  );
  if (!res.ok) {
    throw await parseCuestionarioError(
      res,
      "No se pudo consultar el estado del cuestionario."
    );
  }
  return (await res.json()) as EstadoSesionCuestionarioDTO;
}

/**
 * POST /cuestionarios/{id}/iniciar
 * Inicia un cuestionario ACTIVO, registra el primer ingreso y devuelve el bloque 1.
 */
export async function iniciarCuestionario(
  cuestionarioId: number
): Promise<BloquePreguntasDTO> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/cuestionarios/${cuestionarioId}/iniciar`,
    {
      method: "POST",
      cache: "no-store",
    }
  );
  if (!res.ok) {
    throw await parseCuestionarioError(
      res,
      "No se pudo iniciar el cuestionario."
    );
  }
  return (await res.json()) as BloquePreguntasDTO;
}

/**
 * POST /cuestionarios/{id}/reanudar
 * Reanuda un cuestionario EN_PROCESO consumiendo un ingreso y devuelve el bloque pendiente.
 */
export async function reanudarCuestionario(
  cuestionarioId: number
): Promise<BloquePreguntasDTO> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/cuestionarios/${cuestionarioId}/reanudar`,
    {
      method: "POST",
      cache: "no-store",
    }
  );
  if (!res.ok) {
    throw await parseCuestionarioError(
      res,
      "No se pudo reanudar el cuestionario."
    );
  }
  return (await res.json()) as BloquePreguntasDTO;
}

/**
 * GET /cuestionarios/{id}/bloque-actual
 * Obtiene el bloque pendiente actual sin consumir un nuevo ingreso (útil ante recarga F5).
 */
export async function obtenerBloqueActual(
  cuestionarioId: number
): Promise<BloquePreguntasDTO> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/cuestionarios/${cuestionarioId}/bloque-actual`,
    {
      method: "GET",
      cache: "no-store",
    }
  );
  if (!res.ok) {
    throw await parseCuestionarioError(
      res,
      "No se pudo recuperar el bloque actual del cuestionario."
    );
  }
  return (await res.json()) as BloquePreguntasDTO;
}

/**
 * POST /cuestionarios/{id}/bloques/{nroBloque}/respuestas
 * Persiste las respuestas del bloque y devuelve el siguiente bloque o el resumen final.
 */
export async function guardarRespuestasBloque(
  cuestionarioId: number,
  nroBloque: number,
  respuestas: RespuestaDTO[]
): Promise<ResultadoEnvioBloqueDTO> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/cuestionarios/${cuestionarioId}/bloques/${nroBloque}/respuestas`,
    {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
      },
      body: JSON.stringify(respuestas),
      cache: "no-store",
    }
  );
  if (!res.ok) {
    throw await parseCuestionarioError(
      res,
      "No se pudieron registrar las respuestas del bloque."
    );
  }
  return (await res.json()) as ResultadoEnvioBloqueDTO;
}

/**
 * POST /cuestionarios/{id}/expirar
 * Registra el cierre por vencimiento de tiempo cuando el cronómetro llega a cero.
 */
export async function registrarExpiracion(
  cuestionarioId: number
): Promise<CuestionarioCerradoDTO> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/cuestionarios/${cuestionarioId}/expirar`,
    {
      method: "POST",
      cache: "no-store",
    }
  );
  if (!res.ok) {
    throw await parseCuestionarioError(
      res,
      "No se pudo registrar la expiración del cuestionario."
    );
  }
  return (await res.json()) as CuestionarioCerradoDTO;
}
