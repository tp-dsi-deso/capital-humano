import {
  API_BASE_URL,
  ejecutarFetch,
  getConsultorHeaders,
  parseApiError,
} from "@/lib/apiClient";
import type {
  CompetenciaCatalogoDTO,
  CriteriosBusquedaPregunta,
  FactorCatalogoDTO,
  PreguntaAltaDTO,
  PreguntaBusquedaDTO,
  PreguntaDetalleDTO,
  PreguntaGeneracionIARequestDTO,
  PreguntaGeneracionIAResponseDTO,
  PreguntaModificacionDTO,
} from "@/types/pregunta";

/**
 * HTTP GET /preguntas/competencias
 */
export async function obtenerCompetencias(): Promise<CompetenciaCatalogoDTO[]> {
  const res = await ejecutarFetch(`${API_BASE_URL}/preguntas/competencias`, {
    cache: "no-store",
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudieron cargar las competencias.");
  }
  return (await res.json()) as CompetenciaCatalogoDTO[];
}

/**
 * HTTP GET /preguntas/competencias/{competenciaId}/factores
 */
export async function obtenerFactoresPorCompetencia(
  competenciaId: number
): Promise<FactorCatalogoDTO[]> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/preguntas/competencias/${competenciaId}/factores`,
    { cache: "no-store" }
  );
  if (!res.ok) {
    throw await parseApiError(res, "No se pudieron cargar los factores.");
  }
  return (await res.json()) as FactorCatalogoDTO[];
}

/**
 * HTTP GET /preguntas?competencia=...&factor=...&nombre=...&estados=...
 */
export async function buscarPreguntas(
  criterios: CriteriosBusquedaPregunta
): Promise<PreguntaBusquedaDTO[]> {
  const params = new URLSearchParams();
  if (criterios.competencia.trim()) {
    params.set("competencia", criterios.competencia.trim());
  }
  if (criterios.factor.trim()) {
    params.set("factor", criterios.factor.trim());
  }
  if (criterios.nombre.trim()) {
    params.set("nombre", criterios.nombre.trim());
  }
  if (criterios.estados.length > 0) {
    params.set("estados", criterios.estados.join(","));
  }

  const query = params.toString();
  const url = query
    ? `${API_BASE_URL}/preguntas?${query}`
    : `${API_BASE_URL}/preguntas`;

  const res = await ejecutarFetch(url, { cache: "no-store" });
  if (!res.ok) {
    throw await parseApiError(res, "Error al consultar preguntas.");
  }
  return (await res.json()) as PreguntaBusquedaDTO[];
}

/**
 * HTTP GET /preguntas/{id}
 */
export async function obtenerDetallePregunta(
  id: number
): Promise<PreguntaDetalleDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/preguntas/${id}`, {
    cache: "no-store",
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se encontró la pregunta solicitada.");
  }
  return (await res.json()) as PreguntaDetalleDTO;
}

/**
 * HTTP POST /preguntas/generar-ia
 */
export async function generarPreguntaIA(
  dto: PreguntaGeneracionIARequestDTO
): Promise<PreguntaGeneracionIAResponseDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/preguntas/generar-ia`, {
    method: "POST",
    headers: getConsultorHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(dto),
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudo generar la pregunta con IA.");
  }
  return (await res.json()) as PreguntaGeneracionIAResponseDTO;
}

/**
 * HTTP POST /preguntas
 */
export async function crearPregunta(
  dto: PreguntaAltaDTO
): Promise<PreguntaDetalleDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/preguntas`, {
    method: "POST",
    headers: getConsultorHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(dto),
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudo registrar la pregunta.");
  }
  return (await res.json()) as PreguntaDetalleDTO;
}

/**
 * HTTP PUT /preguntas/{id}
 */
export async function modificarPregunta(
  id: number,
  dto: PreguntaModificacionDTO
): Promise<PreguntaDetalleDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/preguntas/${id}`, {
    method: "PUT",
    headers: getConsultorHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(dto),
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudo modificar la pregunta.");
  }
  return (await res.json()) as PreguntaDetalleDTO;
}

/**
 * HTTP DELETE /preguntas/{id}
 */
export async function eliminarPregunta(id: number): Promise<void> {
  const res = await ejecutarFetch(`${API_BASE_URL}/preguntas/${id}`, {
    method: "DELETE",
    headers: getConsultorHeaders(),
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudo eliminar la pregunta.");
  }
}
