"use client";

import React from "react";
import { Button, GridBlocksIcon } from "@/components/ui";
import type { CuestionarioCerradoDTO } from "@/types/cuestionario";
import { BannerTopografico } from "./BannerTopografico";
import { BloquesStepper } from "./BloquesStepper";
import {
  formatearFechaHoraCierre,
  formatearPlazoActivacion,
  formatearTiempoOcupado,
} from "./cuestionarioUtils";

export interface PantallaCuestionarioCerradoProps {
  cierre: CuestionarioCerradoDTO;
  onFinalizarSesion: () => void;
}

/**
 * Pantallas 01.3 (Tiempo agotado), 01.4 (Completo - reingreso),
 * 01.5 (Ingresos agotados) y variante Sin contestar (TIEMPO_ACTIVO_VENCIDO).
 */
export function PantallaCuestionarioCerrado({
  cierre,
  onFinalizarSesion,
}: PantallaCuestionarioCerradoProps) {
  const esCompletado = cierre.motivo === "CUESTIONARIO_COMPLETADO";
  const theme = esCompletado ? "success" : "error";

  const getContenido = () => {
    switch (cierre.motivo) {
      case "CUESTIONARIO_COMPLETADO":
        return {
          bannerTitle: `¡Hola de nuevo, ${cierre.candidatoNombre}!`,
          bannerSubtitle:
            "¡Usted ya completó el cuestionario y sus respuestas fueron registradas!",
          cardHeading: "Su respuesta fue registrada exitosamente",
          descripcion: null,
          mostrarTiempoOcupado: true,
          mostrarConfidencialidad: true,
        };
      case "TIEMPO_EN_PROCESO_VENCIDO":
        return {
          bannerTitle: `Hola de nuevo, ${cierre.candidatoNombre}...`,
          bannerSubtitle: "El cuestionario ya ha cerrado.",
          cardHeading: "Cuestionario cerrado por tiempo agotado",
          descripcion: `Lamentamos decirle que se sobrepasó el tiempo máximo permitido para completar este cuestionario (${cierre.tiempoMaximoMinutos} ${
            cierre.tiempoMaximoMinutos === 1 ? "minuto" : "minutos"
          }).`,
          mostrarTiempoOcupado: false,
          mostrarConfidencialidad: false,
        };
      case "ACCESOS_AGOTADOS":
        return {
          bannerTitle: `Hola de nuevo, ${cierre.candidatoNombre}...`,
          bannerSubtitle: "Se ha quedado sin ingresos disponibles.",
          cardHeading: "Cuestionario cerrado por exceso de ingresos",
          descripcion: `Usted ya ingresó ${cierre.cantMaxAccesos} ${
            cierre.cantMaxAccesos === 1 ? "vez" : "veces"
          } al cuestionario y esa era la cantidad máxima permitida. Lamentamos decirle que no podrá terminar el cuestionario.`,
          mostrarTiempoOcupado: false,
          mostrarConfidencialidad: false,
        };
      case "TIEMPO_ACTIVO_VENCIDO":
      default:
        return {
          bannerTitle: `Hola de nuevo, ${cierre.candidatoNombre}...`,
          bannerSubtitle:
            "El plazo para comenzar el cuestionario ha vencido.",
          cardHeading: "Cuestionario cerrado — Sin contestar",
          descripcion: `Lamentamos decirle que venció el plazo habilitado (${formatearPlazoActivacion(
            cierre.tiempoMaxActivoMinutos
          )}) para iniciar el cuestionario, por lo que quedó registrado como «Sin contestar».`,
          mostrarTiempoOcupado: false,
          mostrarConfidencialidad: false,
        };
    }
  };

  const contenido = getContenido();

  return (
    <div className="mx-auto w-full max-w-[820px] flex flex-col gap-5 animate-view-enter">
      <BannerTopografico
        theme={theme}
        title={contenido.bannerTitle}
        subtitle={contenido.bannerSubtitle}
      />

      <section className="rounded-[6px] border border-[var(--borde-tarjeta)] bg-white shadow-[var(--sombra-tarjeta)] overflow-hidden">
        <div className="p-6 sm:p-7 flex flex-col gap-5">
          <div className="space-y-3 text-[15px] text-[var(--texto-primario)]">
            <h2 className="text-[19px] font-bold text-[var(--texto-primario)]">
              {contenido.cardHeading}
            </h2>

            {contenido.descripcion && (
              <p className="leading-relaxed text-[var(--texto-primario)]/90">
                {contenido.descripcion}
              </p>
            )}

            <div className="space-y-1.5 pt-1">
              <p>
                <strong className="font-semibold">
                  Fecha y hora de finalización:{" "}
                </strong>
                <span className="tabular-nums">
                  {formatearFechaHoraCierre(cierre.fechaHoraFinalizacion)}
                </span>
              </p>

              <p>
                <strong className="font-semibold">Ingresos utilizados: </strong>
                <span className="tabular-nums">
                  {cierre.accesosUtilizados} de {cierre.cantMaxAccesos}{" "}
                  {cierre.cantMaxAccesos === 1 ? "ingreso" : "ingresos"}.
                </span>
              </p>

              {contenido.mostrarTiempoOcupado && (
                <p>
                  <strong className="font-semibold">Tiempo ocupado: </strong>
                  <span className="tabular-nums">
                    {formatearTiempoOcupado(cierre.tiempoOcupadoSegundos)}.
                  </span>
                </p>
              )}
            </div>

            {contenido.mostrarConfidencialidad && (
              <p className="pt-1 text-[14.5px] text-[var(--texto-primario)]/90">
                Los resultados son confidenciales y serán analizados por nuestro
                equipo.
              </p>
            )}
          </div>

          {/* Tarjeta de progreso registrado */}
          <div
            className={[
              "rounded-[8px] border-[1.6px] px-5 py-4 flex flex-col gap-4",
              esCompletado
                ? "border-[var(--estado-exito-fuerte)] bg-white"
                : "border-[var(--estado-error-fuerte)] bg-white",
            ].join(" ")}
          >
            <div
              className={`flex items-center gap-2 ${
                esCompletado
                  ? "text-[var(--estado-exito-fuerte)]"
                  : "text-[var(--estado-error-fuerte)]"
              }`}
            >
              <GridBlocksIcon size={19} className="shrink-0" />
              <h3 className="text-[16px] font-semibold">
                Progreso registrado: {cierre.preguntasContestadas}{" "}
                {cierre.preguntasContestadas === 1
                  ? "pregunta contestada"
                  : "preguntas contestadas"}
              </h3>
            </div>

            <BloquesStepper
              totalBloques={cierre.totalBloques}
              bloquesCompletados={
                esCompletado ? cierre.totalBloques : cierre.bloquesCompletados
              }
              marcarPendientesComoIncompletos={!esCompletado}
            />
          </div>
        </div>

        <div className="border-t border-[var(--borde-medio)] bg-white px-6 py-5 flex justify-center">
          <Button
            variant={esCompletado ? "success" : "danger"}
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
