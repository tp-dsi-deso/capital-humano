const ACTIVE_SESSION_PREFIX = "ch_cuestionario_activo_";
const DRAFT_ANSWERS_PREFIX = "ch_cuestionario_borrador_";

/**
 * Formatea segundos restantes como `MM:SS` (o `H:MM:SS` si supera los 99 minutos).
 */
export function formatearCronometro(segundosTotales: number): string {
  const safe = Math.max(0, Math.floor(segundosTotales));
  const horas = Math.floor(safe / 3600);
  const mins = Math.floor((safe % 3600) / 60);
  const secs = safe % 60;

  const pad = (n: number) => String(n).padStart(2, "0");

  if (horas >= 1 && safe >= 6000) {
    return `${horas}:${pad(mins)}:${pad(secs)}`;
  }

  const minutosTotales = Math.floor(safe / 60);
  return `${pad(minutosTotales)}:${pad(secs)}`;
}

/**
 * Formatea el tiempo ocupado en segundos al estilo del diseño (`23:02 minutos.`).
 */
export function formatearTiempoOcupado(segundosTotales: number): string {
  const safe = Math.max(0, Math.floor(segundosTotales));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${pad(mins)}:${pad(secs)} minutos`;
}

/**
 * Formatea una fecha ISO local (`2026-11-25T22:18:00`) a `25/11/2026 - 22:18 hs`.
 */
export function formatearFechaHoraCierre(iso: string | null | undefined): string {
  if (!iso) return "Sin registro";
  const match = iso.match(
    /^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})/
  );
  if (match) {
    const [, anio, mes, dia, hora, minuto] = match;
    return `${dia}/${mes}/${anio} - ${hora}:${minuto} hs`;
  }
  const parsed = new Date(iso);
  if (Number.isNaN(parsed.getTime())) return iso;
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${pad(parsed.getDate())}/${pad(parsed.getMonth() + 1)}/${parsed.getFullYear()} - ${pad(parsed.getHours())}:${pad(parsed.getMinutes())} hs`;
}

/**
 * Formatea la ventana máxima de activación (`tiempoMaxActivoMinutos`) en una unidad legible.
 */
export function formatearPlazoActivacion(minutos: number): string {
  if (!minutos || minutos <= 0) return "el período establecido";
  if (minutos % 1440 === 0) {
    const dias = minutos / 1440;
    return `${dias} ${dias === 1 ? "día" : "días"}`;
  }
  if (minutos % 60 === 0) {
    const horas = minutos / 60;
    return `${horas} ${horas === 1 ? "hora" : "horas"}`;
  }
  return `${minutos} ${minutos === 1 ? "minuto" : "minutos"}`;
}

/**
 * Convierte el campo configurable `instrucciones` de `ConfiguracionGeneral`
 * en líneas limpias (si viene con saltos de línea, cada línea se renderiza como ítem).
 */
export function parsearInstruccionesConfigurables(
  texto: string | null | undefined
): string[] {
  if (!texto || !texto.trim()) {
    return [
      "Asegúrese de contar con una conexión a internet estable y un entorno libre de interrupciones.",
      "Cada pregunta admite una única opción de respuesta.",
      "Si sale del cuestionario, el tiempo seguirá avanzando.",
    ];
  }
  return texto
    .split(/\r?\n/)
    .map((line) => line.trim().replace(/^[-•*]\s*/, ""))
    .filter((line) => line.length > 0);
}

/**
 * Marca que la pestaña actual ya inició o reanudó este cuestionario, para que un
 * refresco (F5) recupere el bloque actual sin consumir un nuevo ingreso.
 */
export function marcarSesionBloqueActiva(cuestionarioId: number): void {
  if (typeof window === "undefined") return;
  try {
    window.sessionStorage.setItem(
      `${ACTIVE_SESSION_PREFIX}${cuestionarioId}`,
      "1"
    );
  } catch {
    // Ignora restricciones de almacenamiento privado.
  }
}

export function tieneSesionBloqueActiva(cuestionarioId: number): boolean {
  if (typeof window === "undefined") return false;
  try {
    return (
      window.sessionStorage.getItem(
        `${ACTIVE_SESSION_PREFIX}${cuestionarioId}`
      ) === "1"
    );
  } catch {
    return false;
  }
}

export function limpiarSesionBloqueActiva(cuestionarioId: number): void {
  if (typeof window === "undefined") return;
  try {
    window.sessionStorage.removeItem(
      `${ACTIVE_SESSION_PREFIX}${cuestionarioId}`
    );
    window.sessionStorage.removeItem(
      `${DRAFT_ANSWERS_PREFIX}${cuestionarioId}`
    );
  } catch {
    // Ignora restricciones de almacenamiento privado.
  }
}

export function guardarBorradorBloque(
  cuestionarioId: number,
  numeroBloque: number,
  selecciones: Record<number, number>
): void {
  if (typeof window === "undefined") return;
  try {
    window.sessionStorage.setItem(
      `${DRAFT_ANSWERS_PREFIX}${cuestionarioId}`,
      JSON.stringify({ numeroBloque, selecciones })
    );
  } catch {
    // Ignora restricciones de almacenamiento privado.
  }
}

export function leerBorradorBloque(
  cuestionarioId: number,
  numeroBloque: number
): Record<number, number> {
  if (typeof window === "undefined") return {};
  try {
    const raw = window.sessionStorage.getItem(
      `${DRAFT_ANSWERS_PREFIX}${cuestionarioId}`
    );
    if (!raw) return {};
    const parsed = JSON.parse(raw) as {
      numeroBloque?: number;
      selecciones?: Record<string, number>;
    };
    if (parsed.numeroBloque !== numeroBloque || !parsed.selecciones) {
      return {};
    }
    const result: Record<number, number> = {};
    for (const [k, v] of Object.entries(parsed.selecciones)) {
      const idPreg = Number(k);
      if (Number.isFinite(idPreg) && typeof v === "number") {
        result[idPreg] = v;
      }
    }
    return result;
  } catch {
    return {};
  }
}
