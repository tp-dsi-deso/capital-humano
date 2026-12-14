/**
 * Utilidades de formato y clasificación visual para el flujo de Orden de Mérito.
 */

export function formatearFechaCorta(iso: string | null | undefined): string {
  if (!iso) return "—";
  const match = iso.match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (match) {
    const [, anio, mes, dia] = match;
    return `${dia}/${mes}/${anio}`;
  }
  const parsed = new Date(iso);
  if (Number.isNaN(parsed.getTime())) return iso;
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${pad(parsed.getDate())}/${pad(parsed.getMonth() + 1)}/${parsed.getFullYear()}`;
}

export function formatearFechaHoraOM(iso: string | null | undefined): string {
  if (!iso) return "—";
  const match = iso.match(/^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})/);
  if (match) {
    const [, anio, mes, dia, hora, minuto] = match;
    return `${dia}/${mes}/${anio} - ${hora}:${minuto} hs`;
  }
  const parsed = new Date(iso);
  if (Number.isNaN(parsed.getTime())) return iso;
  const pad = (n: number) => String(n).padStart(2, "0");
  return `${pad(parsed.getDate())}/${pad(parsed.getMonth() + 1)}/${parsed.getFullYear()} - ${pad(parsed.getHours())}:${pad(parsed.getMinutes())} hs`;
}

export function formatearPuntaje(puntaje: number | null | undefined): string {
  if (puntaje === null || puntaje === undefined || Number.isNaN(puntaje)) {
    return "—";
  }
  return puntaje.toFixed(2);
}

export function getBadgeEstadoCuestionario(estado: string): {
  label: string;
  className: string;
} {
  switch (estado) {
    case "COMPLETO":
      return {
        label: "Completo",
        className:
          "bg-[var(--superficie-exito-sutil)] text-[var(--estado-exito-fuerte)] border border-[var(--estado-exito-fuerte)]/35",
      };
    case "EN_PROCESO":
      return {
        label: "En proceso",
        className:
          "bg-[var(--superficie-marca-sutil)] text-[var(--brand-primario-fuerte)] border border-[var(--brand-primario-fuerte)]/30",
      };
    case "ACTIVO":
      return {
        label: "Activo",
        className:
          "bg-[var(--superficie-sutil)] text-[var(--texto-secundario)] border border-[var(--borde-suave)]",
      };
    case "INCOMPLETO":
      return {
        label: "Incompleto",
        className:
          "bg-[var(--superficie-error-sutil)] text-[var(--estado-error-fuerte)] border border-[var(--estado-error-fuerte)]/35",
      };
    case "SIN_CONTESTAR":
      return {
        label: "Sin contestar",
        className:
          "bg-[var(--superficie-advertencia-sutil)] text-[var(--estado-advertencia-fuerte)] border border-[var(--borde-advertencia)]",
      };
    default:
      return {
        label: estado,
        className:
          "bg-[var(--superficie-secundaria)] text-[var(--texto-secundario)] border border-[var(--borde-suave)]",
      };
  }
}
