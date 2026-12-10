import {
  API_BASE_URL,
  ejecutarFetch,
  getConsultorHeaders,
  parseApiError,
} from "@/lib/apiClient";
import type {
  DetalleCandidatoEvaluacionesDTO,
  EvaluacionResumenDTO,
  FormatoExportacion,
  OrdenMeritoDTO,
  PuestoOrdenMeritoDTO,
} from "@/types/ordenMerito";
import {
  extraerNombreArchivo,
  type ArchivoExportado,
} from "@/lib/fileDownload";

/**
 * GET /orden-merito/puestos
 * Busca puestos activos por código, nombre y empresa (todos opcionales).
 */
export async function buscarPuestosOrdenMerito(params: {
  codigo?: string;
  nombre?: string;
  empresa?: string;
}): Promise<PuestoOrdenMeritoDTO[]> {
  const query = new URLSearchParams();
  if (params.codigo?.trim()) query.set("codigo", params.codigo.trim());
  if (params.nombre?.trim()) query.set("nombre", params.nombre.trim());
  if (params.empresa?.trim()) query.set("empresa", params.empresa.trim());

  const qs = query.toString();
  const url = `${API_BASE_URL}/orden-merito/puestos${qs ? `?${qs}` : ""}`;

  const res = await ejecutarFetch(url, {
    method: "GET",
    cache: "no-store",
  });
  if (!res.ok) {
    throw await parseApiError(res, "No se pudo consultar la lista de puestos.");
  }
  return (await res.json()) as PuestoOrdenMeritoDTO[];
}

/**
 * GET /orden-merito/puestos/{id}/evaluaciones
 * Obtiene las evaluaciones disponibles para el puesto seleccionado.
 */
export async function obtenerEvaluacionesPuesto(
  puestoId: number,
): Promise<EvaluacionResumenDTO[]> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/orden-merito/puestos/${puestoId}/evaluaciones`,
    {
      method: "GET",
      cache: "no-store",
    },
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No se pudieron obtener las evaluaciones del puesto.",
    );
  }
  return (await res.json()) as EvaluacionResumenDTO[];
}

/**
 * GET /orden-merito/calcular?puestoId={id}&evaluaciones={ids}
 * Calcula el orden de mérito para el puesto y las evaluaciones elegidas.
 */
export async function calcularOrdenMerito(
  puestoId: number,
  evaluacionesIds: number[],
): Promise<OrdenMeritoDTO> {
  const query = new URLSearchParams();
  query.set("puestoId", String(puestoId));
  evaluacionesIds.forEach((id) => query.append("evaluaciones", String(id)));

  const res = await ejecutarFetch(
    `${API_BASE_URL}/orden-merito/calcular?${query.toString()}`,
    {
      method: "GET",
      headers: getConsultorHeaders(),
      cache: "no-store",
    },
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No se pudo calcular el orden de mérito solicitado.",
    );
  }
  return (await res.json()) as OrdenMeritoDTO;
}

/**
 * GET /orden-merito/candidatos/{id}/detalle?evaluaciones={ids}
 * Obtiene el desglose individual por evaluación de un candidato.
 */
export async function obtenerDetalleCandidatoOrdenMerito(
  candidatoId: number,
  evaluacionesIds: number[],
): Promise<DetalleCandidatoEvaluacionesDTO> {
  const query = new URLSearchParams();
  evaluacionesIds.forEach((id) => query.append("evaluaciones", String(id)));

  const res = await ejecutarFetch(
    `${API_BASE_URL}/orden-merito/candidatos/${candidatoId}/detalle?${query.toString()}`,
    {
      method: "GET",
      cache: "no-store",
    },
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No se pudo obtener el detalle del candidato.",
    );
  }
  return (await res.json()) as DetalleCandidatoEvaluacionesDTO;
}

/**
 * GET /orden-merito/exportar?puestoId={id}&evaluaciones={ids}&formato=PDF|EXCEL
 * Invoca el patrón Bridge de exportación en el backend y devuelve el archivo binario.
 */
export async function exportarOrdenMeritoArchivo(
  puestoId: number,
  evaluacionesIds: number[],
  formato: FormatoExportacion,
): Promise<ArchivoExportado> {
  const query = new URLSearchParams();
  query.set("puestoId", String(puestoId));
  evaluacionesIds.forEach((id) => query.append("evaluaciones", String(id)));
  query.set("formato", formato);

  const res = await ejecutarFetch(
    `${API_BASE_URL}/orden-merito/exportar?${query.toString()}`,
    {
      method: "GET",
      headers: getConsultorHeaders(),
      cache: "no-store",
    },
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      `No se pudo exportar el orden de mérito en formato ${formato}.`,
    );
  }

  const blob = await res.blob();
  const fallback =
    formato === "EXCEL" ? "orden-de-merito.xlsx" : "orden-de-merito.pdf";
  const nombreArchivo = extraerNombreArchivo(
    res.headers.get("Content-Disposition"),
    fallback,
  );
  return { blob, nombreArchivo };
}