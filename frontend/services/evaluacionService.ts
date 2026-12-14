import {
  API_BASE_URL,
  ejecutarFetch,
  getConsultorHeaders,
  parseApiError,
} from "@/lib/apiClient";
import {
  extraerNombreArchivo,
  type ArchivoExportado,
} from "@/lib/fileDownload";
import type {
  CandidatoBusquedaDTO,
  CriteriosBusquedaCandidato,
  EvaluacionAltaDTO,
  EvaluacionGeneradaDTO,
  PuestoBusquedaDTO,
  PuestoDetalleDTO,
  UltimaEvaluacionConsultorResponseDTO,
} from "@/types/evaluacion";
import type { FormatoExportacion } from "@/types/ordenMerito";

/**
 * HTTP GET /evaluaciones/candidatos?apellido=...&nombre=...&nroCandidato=...&estados=...
 */
export async function buscarCandidatos(
  criterios: CriteriosBusquedaCandidato,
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
      "No fue posible obtener los candidatos. Intente nuevamente.",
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
  puestoId: number,
): Promise<PuestoDetalleDTO> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/evaluaciones/puestos/${puestoId}`,
    { cache: "no-store" },
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No fue posible obtener las características del puesto.",
    );
  }
  return (await res.json()) as PuestoDetalleDTO;
}

/**
 * HTTP POST /evaluaciones
 */
export async function generarEvaluacion(
  payload: EvaluacionAltaDTO,
): Promise<EvaluacionGeneradaDTO> {
  const res = await ejecutarFetch(`${API_BASE_URL}/evaluaciones`, {
    method: "POST",
    headers: getConsultorHeaders({ "Content-Type": "application/json" }),
    body: JSON.stringify(payload),
  });
  if (!res.ok) {
    throw await parseApiError(
      res,
      "Ocurrió un error al generar la evaluación. Por favor, intente nuevamente.",
    );
  }
  return (await res.json()) as EvaluacionGeneradaDTO;
}

/**
 * HTTP GET /evaluaciones/{evaluacionId}/exportar?formato=PDF|EXCEL
 * Invoca el patrón Bridge de exportación para descargar el listado de claves
 * de ingreso de los candidatos de la evaluación.
 */
export async function exportarClavesEvaluacionArchivo(
  evaluacionId: number,
  formato: FormatoExportacion,
): Promise<ArchivoExportado> {
  const query = new URLSearchParams({ formato });
  const res = await ejecutarFetch(
    `${API_BASE_URL}/evaluaciones/${evaluacionId}/exportar?${query.toString()}`,
    {
      method: "GET",
      headers: getConsultorHeaders(),
      cache: "no-store",
    },
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      `No se pudo exportar el listado de claves en formato ${formato}.`,
    );
  }

  const blob = await res.blob();
  const ext = formato === "EXCEL" ? "xlsx" : "pdf";
  const nombreArchivo = extraerNombreArchivo(
    res.headers.get("Content-Disposition"),
    `claves-evaluacion-${evaluacionId}.${ext}`,
  );
  return { blob, nombreArchivo };
}

/**
 * HTTP GET /evaluaciones/ultima
 * Obtiene la última evaluación creada por el consultor activo, o null si aún no creó ninguna (HTTP 204).
 */
export async function obtenerUltimaEvaluacionConsultor(): Promise<UltimaEvaluacionConsultorResponseDTO | null> {
  const res = await ejecutarFetch(`${API_BASE_URL}/evaluaciones/ultima`, {
    method: "GET",
    headers: getConsultorHeaders(),
    cache: "no-store",
  });
  if (res.status === 204) {
    return null;
  }
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No se pudo consultar la última evaluación creada.",
    );
  }
  return (await res.json()) as UltimaEvaluacionConsultorResponseDTO;
}