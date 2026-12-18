import {
  API_BASE_URL,
  ejecutarFetch,
  getConsultorHeaders,
  parseApiError,
} from "@/lib/apiClient";
import type {
  EmpresaResponseDTO,
  PuestoAltaRequestDTO,
  PuestoAltaResponseDTO,
} from "@/types/puesto";

/**
 * HTTP GET /puestos/empresas
 */
export async function obtenerEmpresas(): Promise<EmpresaResponseDTO[]> {
  const res = await ejecutarFetch(`${API_BASE_URL}/puestos/empresas`, {
    cache: "no-store",
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudieron cargar las empresas.");
  }
  return (await res.json()) as EmpresaResponseDTO[];
}

/**
 * HTTP POST /puestos
 */
export async function crearPuesto(
  dto: PuestoAltaRequestDTO
): Promise<PuestoAltaResponseDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/puestos`, {
    method: "POST",
    headers: getConsultorHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(dto),
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudo registrar el puesto.");
  }
  return (await res.json()) as PuestoAltaResponseDTO;
}
