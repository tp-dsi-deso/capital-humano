"use client";

import React, { useState } from "react";
import {
  Button,
  ClockIcon,
  GridBlocksIcon,
  LogInIcon,
} from "@/components/ui";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import type { InstruccionesCuestionarioDTO } from "@/types/cuestionario";
import { BannerTopografico } from "./BannerTopografico";
import { parsearInstruccionesConfigurables } from "./cuestionarioUtils";

export interface PantallaInstruccionesCuestionarioProps {
  datos: InstruccionesCuestionarioDTO;
  iniciando: boolean;
  onComenzar: () => void;
  onCancelar: () => void;
}

/**
 * Pantalla 01: Instrucciones iniciales para cuestionarios en estado ACTIVO.
 */
export function PantallaInstruccionesCuestionario({
  datos,
  iniciando,
  onComenzar,
  onCancelar,
}: PantallaInstruccionesCuestionarioProps) {
  const [aceptoReglas, setAceptoReglas] = useState(false);
  const [mostrarErrorAceptacion, setMostrarErrorAceptacion] = useState(false);

  const lineasInstrucciones = parsearInstruccionesConfigurables(
    datos.instrucciones
  );

  const estructuraResumen =
    datos.totalBloques * datos.preguntasPorBloque === datos.totalPreguntas
      ? `${datos.totalBloques} ${
          datos.totalBloques === 1 ? "bloque" : "bloques"
        } de ${datos.preguntasPorBloque} ${
          datos.preguntasPorBloque === 1 ? "pregunta" : "preguntas"
        }`
      : `${datos.totalBloques} ${
          datos.totalBloques === 1 ? "bloque" : "bloques"
        } (${datos.totalPreguntas} ${
          datos.totalPreguntas === 1 ? "pregunta" : "preguntas"
        })`;

  const handleClickComenzar = () => {
    if (!aceptoReglas) {
      setMostrarErrorAceptacion(true);
      emitirAlertaSonoraSuave();
      return;
    }
    onComenzar();
  };

  return (
    <div className="mx-auto w-full max-w-[1040px] flex flex-col gap-5 animate-view-enter">
      <BannerTopografico
        theme="neutral"
        title={`¡Bienvenido, ${datos.candidatoNombre}!`}
        subtitle={
          <>
            Para avanzar en su postulación para el puesto de{" "}
            <strong className="font-semibold text-[var(--brand-primario-fuerte)]">
              {datos.puestoNombre}
            </strong>{" "}
            en{" "}
            <strong className="font-semibold text-[var(--brand-primario-fuerte)]">
              {datos.empresaNombre}
            </strong>
            , lea atentamente las pautas antes de comenzar.
          </>
        }
      />

      <section className="rounded-[6px] border border-[var(--borde-tarjeta)] bg-white shadow-[var(--sombra-tarjeta)] overflow-hidden">
        <div className="p-5 sm:p-6 flex flex-col gap-5">
          {/* Tres tarjetas de reglas fijas del negocio */}
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="rounded-[8px] border border-[var(--borde-tarjeta)] bg-[var(--superficie-marca-sutil)] p-4 flex flex-col gap-2">
              <div className="flex items-center gap-2 text-[var(--brand-primario-fuerte)]">
                <ClockIcon size={19} className="shrink-0" />
                <h2 className="text-[16px] font-semibold text-[var(--texto-primario)]">
                  Tiempo máximo
                </h2>
              </div>
              <p className="text-[16px] font-bold text-[var(--brand-primario-fuerte)]">
                {datos.tiempoMaximoMinutos}{" "}
                {datos.tiempoMaximoMinutos === 1 ? "minuto" : "minutos"}
              </p>
              <p className="text-[13.5px] leading-snug text-[var(--texto-primario)]/85">
                El tiempo corre de corrido desde que inicia la evaluación.
                Incluso si cierra la sesión.
              </p>
            </div>

            <div className="rounded-[8px] border border-[var(--borde-tarjeta)] bg-[var(--superficie-marca-sutil)] p-4 flex flex-col gap-2">
              <div className="flex items-center gap-2 text-[var(--brand-primario-fuerte)]">
                <LogInIcon size={19} className="shrink-0" />
                <h2 className="text-[16px] font-semibold text-[var(--texto-primario)]">
                  Ingresos permitidos
                </h2>
              </div>
              <p className="text-[16px] font-bold text-[var(--brand-primario-fuerte)]">
                Hasta {datos.cantMaxAccesos}{" "}
                {datos.cantMaxAccesos === 1 ? "ingreso" : "ingresos"}
              </p>
              <p className="text-[13.5px] leading-snug text-[var(--texto-primario)]/85">
                Puede pausar y retomar, pero cada reingreso cuenta como un
                acceso consumido.
              </p>
            </div>

            <div className="rounded-[8px] border border-[var(--borde-tarjeta)] bg-[var(--superficie-marca-sutil)] p-4 flex flex-col gap-2">
              <div className="flex items-center gap-2 text-[var(--brand-primario-fuerte)]">
                <GridBlocksIcon size={19} className="shrink-0" />
                <h2 className="text-[16px] font-semibold text-[var(--texto-primario)]">
                  Estructura del cuestionario
                </h2>
              </div>
              <p className="text-[16px] font-bold text-[var(--brand-primario-fuerte)]">
                {estructuraResumen}
              </p>
              <p className="text-[13.5px] leading-snug text-[var(--texto-primario)]/85">
                Sin retroceso. Una vez enviado el bloque, no podrá volver para
                editar ni ver sus respuestas.
              </p>
            </div>
          </div>

          {/* Caja de instrucciones configurables (ConfiguracionGeneral) + checkbox */}
          <div className="rounded-[8px] bg-[var(--superficie-secundaria)] border border-[var(--borde-suave)] p-4 sm:p-5 flex flex-col gap-4">
            <div className="space-y-2.5">
              <h2 className="text-[16px] font-semibold text-[var(--texto-primario)]">
                Antes de empezar...
              </h2>

              {lineasInstrucciones.length > 1 ? (
                <ul className="list-disc pl-5 space-y-1.5 text-[14.5px] leading-relaxed text-[var(--texto-primario)]">
                  {lineasInstrucciones.map((linea, idx) => (
                    <li key={idx}>{linea}</li>
                  ))}
                </ul>
              ) : (
                <p className="text-[14.5px] leading-relaxed text-[var(--texto-primario)]">
                  {lineasInstrucciones[0]}
                </p>
              )}
            </div>

            <div>
              <label
                htmlFor="chk-acepto-reglas"
                className={[
                  "flex items-center gap-3 rounded-[6px] bg-white px-4 py-3 border transition-colors cursor-pointer select-none",
                  mostrarErrorAceptacion && !aceptoReglas
                    ? "border-[var(--estado-error-fuerte)] bg-[var(--superficie-error-sutil)]"
                    : "border-[var(--borde-suave)] hover:border-[var(--brand-primario-fuerte)]/60",
                ].join(" ")}
              >
                <input
                  id="chk-acepto-reglas"
                  type="checkbox"
                  checked={aceptoReglas}
                  onChange={(e) => {
                    setAceptoReglas(e.target.checked);
                    if (e.target.checked) setMostrarErrorAceptacion(false);
                  }}
                  className="h-4 w-4 accent-[var(--brand-primario-fuerte)] rounded cursor-pointer shrink-0"
                />
                <span className="text-[14.5px] font-semibold text-[var(--texto-primario)]">
                  He leído y comprendido las condiciones y reglas del
                  cuestionario.
                </span>
              </label>

              {mostrarErrorAceptacion && !aceptoReglas && (
                <p
                  role="alert"
                  className="mt-1.5 text-[13px] font-medium text-[var(--estado-error-fuerte)]"
                >
                  Debe aceptar las condiciones y reglas del cuestionario antes
                  de comenzar.
                </p>
              )}
            </div>
          </div>
        </div>

        {/* Barra de acciones */}
        <div className="border-t border-[var(--borde-medio)] bg-white px-5 sm:px-6 py-4 flex flex-wrap items-center justify-between gap-3">
          <Button variant="secondary" onClick={onCancelar} disabled={iniciando}>
            Cancelar
          </Button>

          <Button
            variant="primary"
            softDisabled={!aceptoReglas}
            disabled={iniciando}
            onClick={handleClickComenzar}
          >
            {iniciando ? "Iniciando..." : "Comenzar"}
          </Button>
        </div>
      </section>
    </div>
  );
}
