import {
  API_BASE_URL,
  ejecutarFetch,
  getConsultorHeaders,
  parseApiError,
} from "@/lib/apiClient";
import type {
  CompetenciaAltaRequestDTO,
  CompetenciaAltaResponseDTO,
} from "@/types/competencia";

/**
 * HTTP POST /competencias
 */
export async function crearCompetencia(
  dto: CompetenciaAltaRequestDTO
): Promise<CompetenciaAltaResponseDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/competencias`, {
    method: "POST",
    headers: getConsultorHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(dto),
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudo registrar la competencia.");
  }
  return (await res.json()) as CompetenciaAltaResponseDTO;
}
