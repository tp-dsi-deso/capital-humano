import {
  API_BASE_URL,
  getConsultorHeaders,
  parseApiError,
} from "@/lib/apiClient";
import type {
  CandidatoBusquedaDTO,
  CriteriosBusquedaCandidato,
  EvaluacionAltaDTO,
  EvaluacionGeneradaDTO,
  PuestoBusquedaDTO,
  PuestoDetalleDTO,
} from "@/types/evaluacion";

async function ejecutarFetch(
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
 * HTTP GET /evaluaciones/candidatos?apellido=...&nombre=...&nroCandidato=...&estados=...
 */
export async function buscarCandidatos(
  criterios: CriteriosBusquedaCandidato
): Promise<CandidatoBusquedaDTO[]> {
  const params = new URLSearchParams();
  if (criterios.apellido.trim()) {
    params.set("apellido", criterios.apellido.trim());
  }
  if (criterios.nombre.trim()) {
    params.set("nombre", criterios.nombre.trim());
  }
  if (criterios.nroCandidato.trim()) {
    params.set("nroCandidato", criterios.nroCandidato.trim());
  }
  if (criterios.estados.length > 0) {
    params.set("estados", criterios.estados.join(","));
  }

  const query = params.toString();
  const url = query
    ? `${API_BASE_URL}/evaluaciones/candidatos?${query}`
    : `${API_BASE_URL}/evaluaciones/candidatos`;

  const res = await ejecutarFetch(url, { cache: "no-store" });
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No fue posible obtener los candidatos. Intente nuevamente."
    );
  }
  return (await res.json()) as CandidatoBusquedaDTO[];
}

/**
 * HTTP GET /evaluaciones/puestos
 */
export async function buscarPuestos(): Promise<PuestoBusquedaDTO[]> {
  const res = await ejecutarFetch(`${API_BASE_URL}/evaluaciones/puestos`, {
    cache: "no-store",
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudo cargar el catálogo de puestos.");
  }
  return (await res.json()) as PuestoBusquedaDTO[];
}

/**
 * HTTP GET /evaluaciones/puestos/{puestoId}
 */
export async function obtenerDetallePuesto(
  puestoId: number
): Promise<PuestoDetalleDTO> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/evaluaciones/puestos/${puestoId}`,
    { cache: "no-store" }
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No fue posible obtener las características del puesto."
    );
  }
  return (await res.json()) as PuestoDetalleDTO;
}

/**
 * HTTP POST /evaluaciones
 */
export async function generarEvaluacion(
  payload: EvaluacionAltaDTO
): Promise<EvaluacionGeneradaDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/evaluaciones`, {
    method: "POST",
    headers: getConsultorHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });
  if (!res.ok) {
    throw await parseApiError(
      res,
      "Ocurrió un error al generar la evaluación. Por favor, intente nuevamente."
    );
  }
  return (await res.json()) as EvaluacionGeneradaDTO;
}
