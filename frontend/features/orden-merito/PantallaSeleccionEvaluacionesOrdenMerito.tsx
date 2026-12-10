"use client";

import React from "react";
import {
  Button,
  Card,
  CheckCircleEmptyIcon,
  CheckCircleSelectedIcon,
  FilterChip,
  Tooltip,
} from "@/components/ui";
import type {
  EvaluacionResumenDTO,
  PuestoOrdenMeritoDTO,
} from "@/types/ordenMerito";
import { formatearFechaHoraOM } from "./ordenMeritoUtils";

export interface PantallaSeleccionEvaluacionesOrdenMeritoProps {
  puesto: PuestoOrdenMeritoDTO;
  evaluaciones: EvaluacionResumenDTO[];
  seleccionadasIds: number[];
  onSeleccionadasChange: (ids: number[]) => void;
  calculando: boolean;
  onAtras: () => void;
  onCancelar: () => void;
  onConfirmar: () => void;
}

/**
 * Paso 2 (CU 28): Selección de una, varias o TODAS las evaluaciones del puesto
 * usando el mismo estilo de tabla y selección de filas del CU 25.
 */
export function PantallaSeleccionEvaluacionesOrdenMerito({
  puesto,
  evaluaciones,
  seleccionadasIds,
  onSeleccionadasChange,
  calculando,
  onAtras,
  onCancelar,
  onConfirmar,
}: PantallaSeleccionEvaluacionesOrdenMeritoProps) {
  const todasSeleccionadas =
    evaluaciones.length > 0 &&
    evaluaciones.every((ev) => seleccionadasIds.includes(ev.codigo));

  const toggleEvaluacion = (id: number) => {
    if (seleccionadasIds.includes(id)) {
      onSeleccionadasChange(seleccionadasIds.filter((x) => x !== id));
    } else {
      onSeleccionadasChange([...seleccionadasIds, id]);
    }
  };

  const toggleTodas = () => {
    if (todasSeleccionadas) {
      onSeleccionadasChange([]);
    } else {
      onSeleccionadasChange(evaluaciones.map((e) => e.codigo));
    }
  };

  return (
    <div className="flex flex-col gap-5">
      {/* Tarjeta 1: Contexto del puesto seleccionado */}
      <Card>
        <h2 className="titulo-h3 text-[var(--texto-primario)] mb-3">
          Puesto seleccionado
        </h2>
        <div className="grid grid-cols-1 sm:grid-cols-3 gap-3 text-[15px]">
          <div>
            <span className="text-[var(--texto-secundario)]">Código: </span>
            <span className="font-semibold text-[var(--brand-primario-fuerte)] tabular-nums">
              {puesto.codigo}
            </span>
          </div>
          <div>
            <span className="text-[var(--texto-secundario)]">Puesto: </span>
            <span className="font-semibold text-[var(--brand-primario-fuerte)]">
              {puesto.nombre}
            </span>
          </div>
          <div>
            <span className="text-[var(--texto-secundario)]">Empresa: </span>
            <span className="font-semibold text-[var(--texto-primario)]">
              {puesto.empresa}
            </span>
          </div>
        </div>
      </Card>

      {/* Tarjeta 2: Evaluaciones disponibles */}
      <Card>
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div>
            <h2 className="titulo-h3 text-[var(--texto-primario)]">
              Evaluaciones disponibles ({evaluaciones.length})
            </h2>
            <p className="text-[13.5px] text-[var(--texto-secundario)] mt-0.5">
              Seleccione una o más evaluaciones para consolidar el orden de
              mérito, o active la opción Todas.
            </p>
          </div>

          <FilterChip
            label="Seleccionar todas"
            selected={todasSeleccionadas}
            onToggle={toggleTodas}
          />
        </div>

        <div className="overflow-x-auto">
          <div className="min-w-[660px]">
            <div className="grid grid-cols-[90px_1.3fr_1.3fr_130px_170px_48px] items-center border-b-2 border-[var(--brand-primario-fuerte)] pb-2.5 px-2 text-[15px] font-medium text-[var(--texto-primario)]">
              <div>Código</div>
              <div>Evaluación</div>
              <div>Fecha de creación</div>
              <div className="text-center">Candidatos</div>
              <div className="text-right pr-2">Cuestionarios completos</div>
              <div className="flex justify-center">
                <Tooltip content="Seleccionar todas las evaluaciones">
                  <button
                    type="button"
                    onClick={toggleTodas}
                    aria-label="Seleccionar todas las evaluaciones"
                    className="inline-flex items-center justify-center text-[var(--brand-primario-fuerte)] hover:opacity-80 cursor-pointer"
                  >
                    {todasSeleccionadas ? (
                      <CheckCircleSelectedIcon size={20} />
                    ) : (
                      <CheckCircleEmptyIcon size={20} />
                    )}
                  </button>
                </Tooltip>
              </div>
            </div>

            <div className="divide-y divide-[var(--borde-medio)]/70">
              {evaluaciones.map((ev) => {
                const marcada = seleccionadasIds.includes(ev.codigo);
                const todosCompletos =
                  ev.cantidadCandidatos > 0 &&
                  ev.cantidadCompletos === ev.cantidadCandidatos;

                return (
                  <div
                    key={ev.codigo}
                    role="row"
                    aria-selected={marcada}
                    tabIndex={0}
                    onClick={() => toggleEvaluacion(ev.codigo)}
                    onKeyDown={(e) => {
                      if (e.key === "Enter" || e.key === " ") {
                        e.preventDefault();
                        toggleEvaluacion(ev.codigo);
                      }
                    }}
                    className={[
                      "grid grid-cols-[90px_1.3fr_1.3fr_130px_170px_48px] items-center px-2 py-2.5 text-[14px] transition-colors cursor-pointer select-none",
                      marcada
                        ? "bg-white text-[var(--brand-primario-fuerte)] font-bold outline-2 -outline-offset-2 outline-[var(--brand-primario-fuerte)] rounded-[3px] z-10"
                        : "bg-transparent text-[var(--texto-primario)] hover:bg-white/80",
                    ].join(" ")}
                  >
                    <div className="tabular-nums">{ev.codigo}</div>

                    <div className="pr-3">{ev.descripcion}</div>

                    <div
                      className={`tabular-nums ${
                        marcada
                          ? "text-[var(--brand-primario-fuerte)]"
                          : "text-[var(--texto-secundario)]"
                      }`}
                    >
                      {formatearFechaHoraOM(ev.fechaCreacion)}
                    </div>

                    <div className="text-center tabular-nums">
                      {ev.cantidadCandidatos}
                    </div>

                    <div className="flex justify-end pr-2">
                      <span
                        className={[
                          "inline-flex items-center rounded-full px-2.5 py-0.5 text-[12px] font-semibold tabular-nums border",
                          todosCompletos
                            ? "bg-[var(--superficie-exito-sutil)] text-[var(--estado-exito-fuerte)] border-[var(--estado-exito-fuerte)]/35"
                            : ev.cantidadCompletos > 0
                              ? "bg-[var(--superficie-advertencia-sutil)] text-[var(--estado-advertencia-fuerte)] border-[var(--borde-advertencia)]"
                              : "bg-[var(--superficie-sutil)] text-[var(--texto-secundario)] border-[var(--borde-suave)]",
                        ].join(" ")}
                      >
                        {ev.cantidadCompletos} / {ev.cantidadCandidatos}
                      </span>
                    </div>

                    <div className="flex items-center justify-center">
                      {marcada ? (
                        <span className="text-[var(--brand-primario-fuerte)]">
                          <CheckCircleSelectedIcon size={20} />
                        </span>
                      ) : (
                        <span className="text-[var(--brand-primario-fuerte)]">
                          <CheckCircleEmptyIcon size={20} />
                        </span>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        </div>

        <div className="mt-4 pt-3 border-t border-[var(--borde-suave)] flex flex-wrap items-center justify-between gap-2 text-[13.5px]">
          <span className="text-[var(--texto-secundario)]">
            {todasSeleccionadas
              ? `Todas las evaluaciones seleccionadas (${seleccionadasIds.length} de ${evaluaciones.length}).`
              : `${seleccionadasIds.length} de ${evaluaciones.length} ${
                  evaluaciones.length === 1
                    ? "evaluación seleccionada"
                    : "evaluaciones seleccionadas"
                }.`}
          </span>

          {seleccionadasIds.length > 1 && (
            <span className="text-[var(--brand-primario-fuerte)] font-medium">
              Los candidatos aptos deben haber completado todas las evaluaciones
              seleccionadas.
            </span>
          )}
        </div>
      </Card>

      {/* Barra inferior */}
      <Card className="py-4">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <Button variant="secondary" onClick={onAtras} disabled={calculando}>
            Atrás
          </Button>

          <div className="flex flex-wrap items-center gap-3">
            <Button
              variant="danger"
              onClick={onCancelar}
              disabled={calculando}
            >
              Cancelar
            </Button>
            <Tooltip
              content="Seleccione al menos una evaluación"
              enabled={seleccionadasIds.length === 0}
            >
              <Button
                variant="success"
                disabled={seleccionadasIds.length === 0 || calculando}
                onClick={onConfirmar}
              >
                {calculando ? "Calculando..." : "Generar orden de mérito"}
              </Button>
            </Tooltip>
          </div>
        </div>
      </Card>
    </div>
  );
}
