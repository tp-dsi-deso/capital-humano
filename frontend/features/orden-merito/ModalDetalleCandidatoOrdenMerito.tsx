"use client";

import React from "react";
import {
  AlertCircleIcon,
  Button,
  DetailModal,
  SpinnerStatusIcon,
} from "@/components/ui";
import type { DetalleCandidatoEvaluacionesDTO } from "@/types/ordenMerito";
import {
  formatearFechaHoraOM,
  formatearPuntaje,
  getBadgeEstadoCuestionario,
} from "./ordenMeritoUtils";

export interface ModalDetalleCandidatoOrdenMeritoProps {
  open: boolean;
  cargando: boolean;
  error: string | null;
  detalle: DetalleCandidatoEvaluacionesDTO | null;
  onClose: () => void;
}

/**
 * Modal de desglose individual por evaluación de un candidato (Paso 7 — Obs. 1 y 2).
 * - Si el cuestionario está COMPLETO: muestra puntaje, fecha de inicio, fecha de fin y accesos.
 * - Si NO está completo: oculta el puntaje (—) y muestra fecha de inicio, último acceso y accesos.
 */
export function ModalDetalleCandidatoOrdenMerito({
  open,
  cargando,
  error,
  detalle,
  onClose,
}: ModalDetalleCandidatoOrdenMeritoProps) {
  return (
    <DetailModal
      open={open}
      title={
        detalle
          ? `Detalle del candidato — ${detalle.nombreCompleto}`
          : "Detalle de evaluaciones del candidato"
      }
      onClose={onClose}
      headerContent={
        detalle && (
          <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-[14px]">
            <div>
              <span className="font-bold text-[var(--texto-primario)]">
                N° Candidato:{" "}
              </span>
              <span className="tabular-nums">#{detalle.nroCandidato}</span>
            </div>
            <div>
              <span className="font-bold text-[var(--texto-primario)]">
                Documento:{" "}
              </span>
              <span className="tabular-nums">
                {detalle.tipoDocumento} {detalle.nroDocumento}
              </span>
            </div>
            <div>
              <span className="font-bold text-[var(--texto-primario)]">
                Puntaje general:{" "}
              </span>
              <span className="font-semibold text-[var(--brand-primario-fuerte)] tabular-nums">
                {formatearPuntaje(detalle.puntajeTotal)}
              </span>
            </div>
          </div>
        )
      }
      summaryFooter={
        detalle && (
          <span>
            {detalle.evaluaciones.length}{" "}
            {detalle.evaluaciones.length === 1
              ? "cuestionario registrado en las evaluaciones seleccionadas"
              : "cuestionarios registrados en las evaluaciones seleccionadas"}
          </span>
        )
      }
      actions={
        <Button variant="primary" onClick={onClose}>
          Cerrar
        </Button>
      }
    >
      {cargando ? (
        <div className="py-10 flex flex-col items-center justify-center gap-2.5 text-[var(--texto-secundario)]">
          <SpinnerStatusIcon
            size={24}
            className="text-[var(--brand-primario-fuerte)] animate-spin"
          />
          <p className="text-[14px]">Cargando desglose del candidato...</p>
        </div>
      ) : error ? (
        <div
          role="alert"
          className="rounded-[6px] border border-[var(--estado-error-fuerte)] bg-[var(--superficie-error-sutil)] px-4 py-3 text-[14px] text-[var(--estado-error-fuerte)] flex items-center gap-2.5"
        >
          <AlertCircleIcon size={18} className="shrink-0" />
          <span>{error}</span>
        </div>
      ) : detalle ? (
        <div className="overflow-x-auto">
          <table className="w-full min-w-[660px] border-collapse text-left text-[13.5px]">
            <thead className="sticky top-0 z-10 bg-[var(--superficie-secundaria)]">
              <tr className="border-b-2 border-[var(--brand-primario-fuerte)] text-[var(--texto-primario)]">
                <th className="py-2.5 pr-2 font-semibold">Evaluación</th>
                <th className="py-2.5 px-2 font-semibold">Estado</th>
                <th className="py-2.5 px-2 font-semibold text-right">
                  Puntaje
                </th>
                <th className="py-2.5 px-2 font-semibold">Fecha inicio</th>
                <th className="py-2.5 px-2 font-semibold">
                  Fecha fin / Último ingreso
                </th>
                <th className="py-2.5 pl-2 font-semibold text-right">
                  Accesos
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#9FA3B0]/55">
              {detalle.evaluaciones.map((item) => {
                const esCompleto = item.estadoCuestionario === "COMPLETO";
                const badge = getBadgeEstadoCuestionario(
                  item.estadoCuestionario
                );

                return (
                  <tr
                    key={item.codigoEvaluacion}
                    className="hover:bg-white/70 transition-colors"
                  >
                    <td className="py-3 pr-2 font-medium text-[var(--brand-primario-fuerte)]">
                      {item.nombreEvaluacion}
                    </td>
                    <td className="py-3 px-2">
                      <span
                        className={`inline-flex items-center rounded-full px-2.5 py-0.5 text-[12px] font-semibold ${badge.className}`}
                      >
                        {badge.label}
                      </span>
                    </td>
                    <td className="py-3 px-2 text-right font-semibold tabular-nums text-[var(--texto-primario)]">
                      {esCompleto ? formatearPuntaje(item.puntajeObtenido) : "—"}
                    </td>
                    <td className="py-3 px-2 tabular-nums text-[var(--texto-secundario)]">
                      {formatearFechaHoraOM(item.fechaInicio)}
                    </td>
                    <td className="py-3 px-2 tabular-nums text-[var(--texto-secundario)]">
                      {esCompleto ? (
                        <span>
                          <strong className="font-medium text-[var(--texto-primario)]">
                            Fin:{" "}
                          </strong>
                          {formatearFechaHoraOM(item.fechaFin)}
                        </span>
                      ) : item.fechaUltimoAcceso ? (
                        <span>
                          <strong className="font-medium text-[var(--texto-primario)]">
                            Últ. ingreso:{" "}
                          </strong>
                          {formatearFechaHoraOM(item.fechaUltimoAcceso)}
                        </span>
                      ) : (
                        "—"
                      )}
                    </td>
                    <td className="py-3 pl-2 text-right tabular-nums font-medium">
                      {item.cantidadAccesos}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>
      ) : null}
    </DetailModal>
  );
}
