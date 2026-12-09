"use client";

import React from "react";
import { ClearXIcon, LockIcon } from "@/components/ui";

export interface BloquesStepperProps {
  totalBloques: number;
  bloquesCompletados: number;
  bloqueActivo?: number | null;
  marcarPendientesComoIncompletos?: boolean;
  atenuarCompletados?: boolean;
  animarEntrada?: boolean;
}

type EstadoVisualBloque = "completed" | "active" | "pending" | "uncompleted";
type StepperItem =
  | { kind: "block"; nro: number }
  | { kind: "ellipsis"; key: string };

const MAX_BLOQUES_SIN_RESUMIR = 6;

/**
 * Construye la secuencia de elementos visibles del stepper.
 * - Hasta 6 bloques: muestra todos (`1 .. N`).
 * - Más de 6 bloques: resume con puntos suspensivos (`...`) para mantener
 *   una única línea legible, p. ej.:
 *   `Bloque 1 — Bloque 2 — Bloque 3 — ... — Bloque 11 — Bloque 12`
 *   y si hay un bloque activo en la zona intermedia, lo mantiene visible.
 */
function construirItemsVisibles(
  totalBloques: number,
  bloqueActivo: number | null
): StepperItem[] {
  if (totalBloques <= MAX_BLOQUES_SIN_RESUMIR) {
    return Array.from({ length: totalBloques }, (_, idx) => ({
      kind: "block" as const,
      nro: idx + 1,
    }));
  }

  // Sin bloque activo intermedio (cierre, finalizado, o activo cerca de los extremos)
  if (
    bloqueActivo === null ||
    bloqueActivo <= 3 ||
    bloqueActivo >= totalBloques - 1
  ) {
    return [
      { kind: "block", nro: 1 },
      { kind: "block", nro: 2 },
      { kind: "block", nro: 3 },
      { kind: "ellipsis", key: "mid" },
      { kind: "block", nro: totalBloques - 1 },
      { kind: "block", nro: totalBloques },
    ];
  }

  if (bloqueActivo === 4) {
    return [
      { kind: "block", nro: 1 },
      { kind: "block", nro: 2 },
      { kind: "block", nro: 3 },
      { kind: "block", nro: 4 },
      { kind: "ellipsis", key: "right" },
      { kind: "block", nro: totalBloques },
    ];
  }

  if (bloqueActivo === totalBloques - 2) {
    return [
      { kind: "block", nro: 1 },
      { kind: "ellipsis", key: "left" },
      { kind: "block", nro: totalBloques - 2 },
      { kind: "block", nro: totalBloques - 1 },
      { kind: "block", nro: totalBloques },
    ];
  }

  return [
    { kind: "block", nro: 1 },
    { kind: "ellipsis", key: "left" },
    { kind: "block", nro: bloqueActivo - 1 },
    { kind: "block", nro: bloqueActivo },
    { kind: "block", nro: bloqueActivo + 1 },
    { kind: "ellipsis", key: "right" },
    { kind: "block", nro: totalBloques },
  ];
}

/**
 * Indicador de progreso por bloques de cuestionario:
 * - Completados: candado verde (bloque irreversible).
 * - Activo: número del bloque en círculo destacado del color primario.
 * - Pendientes: número del bloque en gris neutro.
 * - Incompletos (cierre por vencimiento o exceso de accesos): cruz roja.
 * - Con más de 6 bloques: desactiva la animación escalonada y resume con puntos suspensivos.
 */
export function BloquesStepper({
  totalBloques,
  bloquesCompletados,
  bloqueActivo = null,
  marcarPendientesComoIncompletos = false,
  atenuarCompletados = false,
  animarEntrada = false,
}: BloquesStepperProps) {
  if (totalBloques <= 0) return null;

  const esResumido = totalBloques > MAX_BLOQUES_SIN_RESUMIR;
  const debeAnimar = animarEntrada && !esResumido;
  const items = construirItemsVisibles(totalBloques, bloqueActivo);

  const getEstado = (nro: number): EstadoVisualBloque => {
    if (nro <= bloquesCompletados) return "completed";
    if (marcarPendientesComoIncompletos) return "uncompleted";
    if (bloqueActivo !== null && nro === bloqueActivo) return "active";
    return "pending";
  };

  const getConnectorClass = (estadoActual: EstadoVisualBloque) => {
    switch (estadoActual) {
      case "completed":
        return atenuarCompletados
          ? "bg-[var(--estado-exito-fuerte)]/45"
          : "bg-[var(--estado-exito-fuerte)]";
      case "active":
        return "bg-[var(--brand-primario-fuerte)]";
      case "uncompleted":
        return "bg-[var(--estado-error-fuerte)]/75";
      default:
        return "bg-[var(--stepper-inactivo-conector)]";
    }
  };

  const getEllipsisToneClass = (prevBlockNro: number | null) => {
    if (prevBlockNro === null) return "text-[var(--texto-inactivo)]";
    const estadoPrev = getEstado(prevBlockNro);
    if (estadoPrev === "completed" && !marcarPendientesComoIncompletos) {
      return atenuarCompletados
        ? "text-[var(--estado-exito-fuerte)]/60"
        : "text-[var(--estado-exito-fuerte)]";
    }
    if (estadoPrev === "uncompleted") {
      return "text-[var(--estado-error-fuerte)]";
    }
    return "text-[var(--texto-inactivo)]";
  };

  return (
    <div
      role="list"
      aria-label={`Progreso de ${totalBloques} bloques del cuestionario`}
      className="flex flex-wrap items-center justify-center gap-y-3 gap-x-1.5 sm:gap-x-2"
    >
      {items.map((item, index) => {
        const esUltimo = index === items.length - 1;

        if (item.kind === "ellipsis") {
          const prevItem = items[index - 1];
          const prevNro = prevItem?.kind === "block" ? prevItem.nro : null;
          const nextItem = items[index + 1];
          const nextEstado =
            nextItem?.kind === "block" ? getEstado(nextItem.nro) : "pending";

          return (
            <div
              key={`ellipsis-${item.key}`}
              aria-hidden="true"
              className="inline-flex items-center gap-1.5 sm:gap-2 select-none"
            >
              <span
                className={`px-1 text-[16px] font-bold tracking-[0.2em] leading-none ${getEllipsisToneClass(
                  prevNro
                )}`}
              >
                ...
              </span>
              {!esUltimo && (
                <span
                  className={`h-[1.5px] w-4 sm:w-6 rounded-full ${getConnectorClass(
                    nextEstado
                  )}`}
                />
              )}
            </div>
          );
        }

        const nro = item.nro;
        const estado = getEstado(nro);
        const delayStyle = debeAnimar
          ? { animationDelay: `${index * 65}ms` }
          : undefined;

        return (
          <div
            key={nro}
            role="listitem"
            aria-current={estado === "active" ? "step" : undefined}
            style={delayStyle}
            className={`inline-flex items-center gap-1.5 sm:gap-2 ${
              debeAnimar ? "animate-stagger-in" : ""
            }`}
          >
            <div className="inline-flex items-center gap-1.5 sm:gap-2">
              {estado === "completed" && (
                <span
                  className={`inline-flex h-7 w-7 items-center justify-center rounded-full border-[1.8px] border-[var(--estado-exito-fuerte)] text-[var(--estado-exito-fuerte)] ${
                    atenuarCompletados ? "opacity-60" : ""
                  }`}
                  title={`Bloque ${nro} completado`}
                >
                  <LockIcon size={12} />
                </span>
              )}

              {estado === "active" && (
                <span
                  className="inline-flex h-7 w-7 items-center justify-center rounded-full border-2 border-[var(--brand-primario-fuerte)] bg-[var(--brand-primario-fuerte)] text-[13px] font-bold text-white tabular-nums"
                  title={`Bloque ${nro} en curso`}
                >
                  {nro}
                </span>
              )}

              {estado === "pending" && (
                <span
                  className="inline-flex h-7 w-7 items-center justify-center rounded-full border-[1.6px] border-[var(--stepper-inactivo-borde)] text-[13px] font-medium text-[var(--texto-inactivo)] tabular-nums"
                  title={`Bloque ${nro} pendiente`}
                >
                  {nro}
                </span>
              )}

              {estado === "uncompleted" && (
                <span
                  className="inline-flex h-7 w-7 items-center justify-center text-[var(--estado-error-fuerte)]"
                  title={`Bloque ${nro} sin completar`}
                >
                  <ClearXIcon size={15} />
                </span>
              )}

              <span
                className={[
                  "text-[13px] sm:text-[14px] whitespace-nowrap",
                  estado === "completed"
                    ? `font-medium text-[var(--estado-exito-fuerte)] ${
                        atenuarCompletados ? "opacity-65" : ""
                      }`
                    : estado === "active"
                      ? "font-bold text-[var(--brand-primario-fuerte)]"
                      : estado === "uncompleted"
                        ? "font-medium text-[var(--estado-error-fuerte)]"
                        : "font-medium text-[var(--texto-inactivo)]",
                ].join(" ")}
              >
                Bloque {nro}
              </span>
            </div>

            {!esUltimo && (
              <span
                aria-hidden="true"
                className={`h-[1.5px] ${
                  esResumido ? "w-4 sm:w-6" : "w-6 sm:w-9"
                } rounded-full ${getConnectorClass(estado)}`}
              />
            )}
          </div>
        );
      })}
    </div>
  );
}
