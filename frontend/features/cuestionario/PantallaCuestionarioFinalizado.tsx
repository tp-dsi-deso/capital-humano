"use client";

import React from "react";
import { Button, GridBlocksIcon } from "@/components/ui";
import type { CuestionarioFinalizadoDTO } from "@/types/cuestionario";
import { BannerTopografico } from "./BannerTopografico";
import { BloquesStepper } from "./BloquesStepper";
import {
  formatearFechaHoraCierre,
  formatearTiempoOcupado,
} from "./cuestionarioUtils";

export interface PantallaCuestionarioFinalizadoProps {
  resumen: CuestionarioFinalizadoDTO;
  onFinalizarSesion: () => void;
}

/**
 * Pantalla 03: Confirmación tras enviar el último bloque.
 * Unificada con el encabezado topográfico verde y una animación sobria
 * de confirmación; nunca expone puntajes al candidato.
 */
export function PantallaCuestionarioFinalizado({
  resumen,
  onFinalizarSesion,
}: PantallaCuestionarioFinalizadoProps) {
  return (
    <div className="mx-auto w-full max-w-[820px] flex flex-col gap-5 animate-view-enter">
      <BannerTopografico
        theme="success"
        showAnimatedCheck
        title={`¡Cuestionario completado, ${resumen.candidatoNombre}!`}
        subtitle="Sus respuestas fueron registradas correctamente."
      />

      <section className="rounded-[6px] border border-[var(--borde-tarjeta)] bg-white shadow-[var(--sombra-tarjeta)] overflow-hidden">
        <div className="p-6 sm:p-7 flex flex-col gap-5">
          <div className="space-y-3 text-[15px] text-[var(--texto-primario)]">
            <h2 className="text-[19px] font-bold text-[var(--texto-primario)]">
              Su respuesta fue registrada exitosamente
            </h2>

            <div className="space-y-1.5 pt-1">
              <p>
                <strong className="font-semibold">
                  Fecha y hora de finalización:{" "}
                </strong>
                <span className="tabular-nums">
                  {formatearFechaHoraCierre(resumen.fechaHoraFinalizacion)}
                </span>
              </p>

              <p>
                <strong className="font-semibold">Ingresos utilizados: </strong>
                <span className="tabular-nums">
                  {resumen.accesosUtilizados} de {resumen.cantMaxAccesos}{" "}
                  {resumen.cantMaxAccesos === 1 ? "ingreso" : "ingresos"}.
                </span>
              </p>

              <p>
                <strong className="font-semibold">Tiempo ocupado: </strong>
                <span className="tabular-nums">
                  {formatearTiempoOcupado(resumen.tiempoOcupadoSegundos)}.
                </span>
              </p>
            </div>

            <p className="pt-1 text-[14.5px] text-[var(--texto-primario)]/90">
              Los resultados son confidenciales y serán analizados por nuestro
              equipo.
            </p>
          </div>

          <div className="rounded-[8px] border-[1.6px] border-[var(--estado-exito-fuerte)] bg-white px-5 py-4 flex flex-col gap-4">
            <div className="flex items-center gap-2 text-[var(--estado-exito-fuerte)]">
              <GridBlocksIcon size={19} className="shrink-0" />
              <h3 className="text-[16px] font-semibold">
                Progreso registrado: {resumen.preguntasContestadas}{" "}
                {resumen.preguntasContestadas === 1
                  ? "pregunta contestada"
                  : "preguntas contestadas"}
              </h3>
            </div>

            <BloquesStepper
              totalBloques={resumen.totalBloques}
              bloquesCompletados={resumen.totalBloques}
              animarEntrada
            />
          </div>
        </div>

        <div className="border-t border-[var(--borde-medio)] bg-white px-6 py-5 flex justify-center">
          <Button
            variant="success"
            onClick={onFinalizarSesion}
            className="min-w-[180px]"
          >
            Finalizar sesión
          </Button>
        </div>
      </section>
    </div>
  );
}
