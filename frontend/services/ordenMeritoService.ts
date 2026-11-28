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

export interface ArchivoExportado {
  blob: Blob;
  nombreArchivo: string;
}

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
  puestoId: number
): Promise<EvaluacionResumenDTO[]> {
  const res = await ejecutarFetch(
    `${API_BASE_URL}/orden-merito/puestos/${puestoId}/evaluaciones`,
    {
      method: "GET",
      cache: "no-store",
    }
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No se pudieron obtener las evaluaciones del puesto."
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
  evaluacionesIds: number[]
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
    }
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No se pudo calcular el orden de mérito solicitado."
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
  evaluacionesIds: number[]
): Promise<DetalleCandidatoEvaluacionesDTO> {
  const query = new URLSearchParams();
  evaluacionesIds.forEach((id) => query.append("evaluaciones", String(id)));

  const res = await ejecutarFetch(
    `${API_BASE_URL}/orden-merito/candidatos/${candidatoId}/detalle?${query.toString()}`,
    {
      method: "GET",
      cache: "no-store",
    }
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      "No se pudo obtener el detalle del candidato."
    );
  }
  return (await res.json()) as DetalleCandidatoEvaluacionesDTO;
}

function extraerNombreArchivo(
  contentDisposition: string | null,
  formato: FormatoExportacion
): string {
  const fallback =
    formato === "EXCEL" ? "orden-de-merito.xlsx" : "orden-de-merito.pdf";
  if (!contentDisposition) return fallback;

  const utf8Match = contentDisposition.match(/filename\*=UTF-8''([^;\n]+)/i);
  if (utf8Match?.[1]) {
    try {
      return decodeURIComponent(utf8Match[1].trim().replace(/^"|"$/g, ""));
    } catch {
      return utf8Match[1].trim().replace(/^"|"$/g, "");
    }
  }

  const asciiMatch = contentDisposition.match(/filename="?([^";\n]+)"?/i);
  if (asciiMatch?.[1]) {
    return asciiMatch[1].trim();
  }

  return fallback;
}

/**
 * GET /orden-merito/exportar?puestoId={id}&evaluaciones={ids}&formato=PDF|EXCEL
 * Invoca el patrón Bridge de exportación en el backend y devuelve el archivo binario.
 */
export async function exportarOrdenMeritoArchivo(
  puestoId: number,
  evaluacionesIds: number[],
  formato: FormatoExportacion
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
    }
  );
  if (!res.ok) {
    throw await parseApiError(
      res,
      `No se pudo exportar el orden de mérito en formato ${formato}.`
    );
  }

  const blob = await res.blob();
  const nombreArchivo = extraerNombreArchivo(
    res.headers.get("Content-Disposition"),
    formato
  );
  return { blob, nombreArchivo };
}

/**
 * Dispara la descarga local de un Blob en el navegador limpiando el ObjectURL.
 */
export function descargarBlobEnNavegador(
  blob: Blob,
  nombreArchivo: string
): void {
  const url = URL.createObjectURL(blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = nombreArchivo;
  document.body.appendChild(link);
  link.click();
  document.body.removeChild(link);
  window.setTimeout(() => URL.revokeObjectURL(url), 1000);
}
