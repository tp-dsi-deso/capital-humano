"use client";

import React from "react";
import {
  Button,
  Card,
  PlusIcon,
  SelectInput,
  TextInput,
  Tooltip,
  TrashIcon,
} from "@/components/ui";
import type { CompetenciaCatalogoDTO } from "@/types/pregunta";
import type { CompetenciaPuestoRow, PuestoRowError } from "./puestoFormHelpers";

export interface PanelCompetenciasPuestoProps {
  competencias: CompetenciaCatalogoDTO[];
  filas: CompetenciaPuestoRow[];
  rowErrors: Record<string, PuestoRowError>;
  disabled?: boolean;
  onAgregar: () => void;
  onCambiar: (
    uid: string,
    campo: "competenciaId" | "puntajeMinimo",
    valor: string
  ) => void;
  onEliminar: (uid: string) => void;
}

const TECLAS_NO_ENTERAS = ["-", "+", "e", "E", ".", ","];

/**
 * Panel derecho del alta de puesto para asignar competencias requeridas y su
 * puntaje mínimo entero (0 a 10), evitando selecciones duplicadas.
 */
export function PanelCompetenciasPuesto({
  competencias,
  filas,
  rowErrors,
  disabled = false,
  onAgregar,
  onCambiar,
  onEliminar,
}: PanelCompetenciasPuestoProps) {
  const sinCatalogo = competencias.length === 0;
  const limiteAlcanzado = !sinCatalogo && filas.length >= competencias.length;
  const puedeAgregar = !disabled && !sinCatalogo && !limiteAlcanzado;
  const tooltipAgregar = sinCatalogo
    ? "No hay competencias activas registradas"
    : "Ya se agregaron todas las competencias disponibles";

  return (
    <Card className="flex flex-col p-4 min-[1280px]:p-5 min-h-[460px]">
      <h2 className="titulo-h3 text-center text-[var(--texto-primario)] mb-4">
        Competencias requeridas
      </h2>

      {filas.length === 0 ? (
        <div className="flex-1 flex flex-col items-center justify-center rounded-[6px] border border-dashed border-[var(--borde-medio)] bg-[var(--superficie-primaria)]/70 px-6 py-12 text-center">
          <p className="text-[15px] font-semibold text-[var(--texto-primario)]">
            Sin competencias asociadas
          </p>
          <p className="cuerpo-pequeno text-[var(--texto-secundario)] mt-1.5 max-w-[380px]">
            {sinCatalogo
              ? "Actualmente no hay competencias activas disponibles. Podrá guardar el puesto y asociarlas más adelante."
              : "Agregue las competencias requeridas y su puntaje mínimo. También puede guardar el puesto sin ellas, aunque no podrá evaluarse hasta asociar al menos una."}
          </p>
        </div>
      ) : (
        <>
          <div className="grid grid-cols-[minmax(0,1fr)_128px_36px] items-center gap-2 sm:gap-3 pb-2 text-[15px] font-semibold text-[var(--texto-primario)]">
            <span className="whitespace-nowrap">
              Competencia{" "}
              <span className="text-[var(--estado-error-fuerte)]">*</span>
            </span>
            <span className="whitespace-nowrap">
              Puntaje mín.{" "}
              <span className="text-[var(--estado-error-fuerte)]">*</span>
            </span>
            <span aria-hidden="true" />
          </div>

          <div className="flex-1 flex flex-col gap-2.5 overflow-y-auto max-h-[400px] pr-0.5">
            {filas.map((fila, idx) => {
              const err = rowErrors[fila.uid];
              const ocupadas = new Set(
                filas
                  .filter((otra) => otra.uid !== fila.uid && otra.competenciaId)
                  .map((otra) => otra.competenciaId)
              );
              const opciones = competencias
                .filter(
                  (c) =>
                    String(c.id) === fila.competenciaId ||
                    !ocupadas.has(String(c.id))
                )
                .map((c) => ({ value: String(c.id), label: c.nombre }));

              return (
                <div key={fila.uid} className="flex flex-col gap-1">
                  <div className="grid grid-cols-[minmax(0,1fr)_128px_36px] items-center gap-2 sm:gap-3">
                    <SelectInput
                      aria-label={`Competencia ${idx + 1}`}
                      placeholder="Seleccione competencia"
                      value={fila.competenciaId}
                      options={opciones}
                      disabled={disabled}
                      hasError={Boolean(err?.competenciaId)}
                      onChange={(e) =>
                        onCambiar(fila.uid, "competenciaId", e.target.value)
                      }
                    />

                    <TextInput
                      aria-label={`Puntaje mínimo ${idx + 1}`}
                      inputMode="numeric"
                      maxLength={2}
                      placeholder="0 a 10"
                      value={fila.puntajeMinimo}
                      disabled={disabled}
                      hasError={Boolean(err?.puntajeMinimo)}
                      onKeyDown={(e) => {
                        if (TECLAS_NO_ENTERAS.includes(e.key)) {
                          e.preventDefault();
                        }
                      }}
                      onChange={(e) =>
                        onCambiar(fila.uid, "puntajeMinimo", e.target.value)
                      }
                    />

                    <Tooltip content="Quitar competencia" enabled={!disabled}>
                      <button
                        type="button"
                        disabled={disabled}
                        onClick={() => onEliminar(fila.uid)}
                        aria-label={`Quitar competencia ${idx + 1}`}
                        className={[
                          "inline-flex h-9 w-9 items-center justify-center rounded-md transition-colors",
                          disabled
                            ? "text-[var(--estado-error-disabled)] cursor-not-allowed"
                            : "text-[var(--estado-error-fuerte)] hover:bg-[var(--estado-error-fuerte)]/10 cursor-pointer",
                        ].join(" ")}
                      >
                        <TrashIcon size={20} />
                      </button>
                    </Tooltip>
                  </div>

                  {(err?.competenciaId || err?.puntajeMinimo) && (
                    <div
                      role="alert"
                      className="grid grid-cols-[minmax(0,1fr)_128px_36px] gap-2 sm:gap-3 text-[12px] text-[var(--estado-error-fuerte)] leading-snug"
                    >
                      <span>{err.competenciaId ?? ""}</span>
                      <span>{err.puntajeMinimo ?? ""}</span>
                      <span aria-hidden="true" />
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </>
      )}

      <div className="mt-4 pt-4 border-t border-[var(--brand-primario-fuerte)]/45 flex flex-wrap items-center justify-between gap-3">
        <Tooltip content={tooltipAgregar} enabled={!puedeAgregar && !disabled}>
          <Button
            variant="primary"
            leftIcon={<PlusIcon size={12} />}
            disabled={!puedeAgregar}
            onClick={onAgregar}
          >
            Agregar competencia
          </Button>
        </Tooltip>

        <span className="leyenda tabular-nums">
          {filas.length} {filas.length === 1 ? "competencia" : "competencias"} ·
          Escala 0 a 10
        </span>
      </div>
    </Card>
  );
}
