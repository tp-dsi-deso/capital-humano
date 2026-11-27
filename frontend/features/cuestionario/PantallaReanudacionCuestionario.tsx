"use client";

import React, { useEffect, useRef, useState } from "react";
import {
  Button,
  ClockIcon,
  GridBlocksIcon,
  LogInIcon,
} from "@/components/ui";
import type { ResumenReanudacionDTO } from "@/types/cuestionario";
import { BannerTopografico } from "./BannerTopografico";
import { BloquesStepper } from "./BloquesStepper";
import { HoldConfirmButton } from "./HoldConfirmButton";
import {
  formatearCronometro,
  parsearInstruccionesConfigurables,
} from "./cuestionarioUtils";

export interface PantallaReanudacionCuestionarioProps {
  datos: ResumenReanudacionDTO;
  reanudando: boolean;
  onContinuar: () => void;
  onCancelar: () => void;
  onTiempoAgotado: () => void;
}

/**
 * Pantalla 01.2: Reanudación para cuestionarios EN_PROCESO vigentes con accesos disponibles.
 * Muestra el temporizador en vivo y exige mantener presionado "Continuar" durante 1,5 s.
 */
export function PantallaReanudacionCuestionario({
  datos,
  reanudando,
  onContinuar,
  onCancelar,
  onTiempoAgotado,
}: PantallaReanudacionCuestionarioProps) {
  const [segundosRestantes, setSegundosRestantes] = useState<number>(
    Math.max(0, datos.tiempoRestanteSegundos)
  );
  const [mostrarHintHold, setMostrarHintHold] = useState(false);

  const expiracionDisparadaRef = useRef(false);
  const hintTimeoutRef = useRef<number | null>(null);

  useEffect(() => {
    expiracionDisparadaRef.current = false;
    const inicial = Math.max(0, datos.tiempoRestanteSegundos);
    setSegundosRestantes(inicial);

    if (inicial <= 0) {
      expiracionDisparadaRef.current = true;
      onTiempoAgotado();
      return;
    }

    const deadlineMs = Date.now() + inicial * 1000;
    const intervalId = window.setInterval(() => {
      const restantes = Math.max(0, Math.ceil((deadlineMs - Date.now()) / 1000));
      setSegundosRestantes(restantes);
      if (restantes <= 0 && !expiracionDisparadaRef.current) {
        expiracionDisparadaRef.current = true;
        window.clearInterval(intervalId);
        onTiempoAgotado();
      }
    }, 500);

    return () => {
      window.clearInterval(intervalId);
    };
  }, [datos.cuestionarioId, datos.tiempoRestanteSegundos, onTiempoAgotado]);

  useEffect(() => {
    return () => {
      if (hintTimeoutRef.current !== null) {
        window.clearTimeout(hintTimeoutRef.current);
      }
    };
  }, []);

  const handleShortClick = () => {
    setMostrarHintHold(true);
    if (hintTimeoutRef.current !== null) {
      window.clearTimeout(hintTimeoutRef.current);
    }
    hintTimeoutRef.current = window.setTimeout(() => {
      setMostrarHintHold(false);
    }, 3200);
  };

  const lineasInstrucciones = parsearInstruccionesConfigurables(
    datos.instrucciones
  );
  const proximoIngreso = datos.accesosUtilizados + 1;
  const esUltimoIngreso = proximoIngreso >= datos.cantMaxAccesos;
  const tiempoCritico = segundosRestantes <= 300;

  return (
    <div className="mx-auto w-full max-w-[820px] flex flex-col gap-5 animate-view-enter">
      <BannerTopografico
        theme="neutral"
        title={`¡Hola de nuevo, ${datos.candidatoNombre}!`}
        subtitle="Revise el estado actual antes de consumir un nuevo acceso al cuestionario."
      />

      <section className="rounded-[6px] border border-[#7C8296] bg-white shadow-[0_3px_10px_rgba(37,46,78,0.10)] overflow-hidden">
        <div className="p-5 sm:p-6 flex flex-col gap-5">
          {/* Progreso actual */}
          <div className="rounded-[8px] border border-[#8E93A6] bg-white px-5 py-4 flex flex-col gap-4">
            <div className="flex items-center gap-2 text-[var(--brand-primario-fuerte)]">
              <GridBlocksIcon size={19} className="shrink-0" />
              <h2 className="text-[16px] font-semibold text-[var(--texto-primario)]">
                Progreso actual: ¡Va por el bloque {datos.numeroBloqueARetomar}!
              </h2>
            </div>

            <BloquesStepper
              totalBloques={datos.totalBloques}
              bloquesCompletados={datos.bloquesCompletados}
              bloqueActivo={datos.numeroBloqueARetomar}
            />
          </div>

          {/* Dos métricas en vivo: tiempo restante e ingresos utilizados */}
          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div
              className={[
                "rounded-[8px] border p-4 flex flex-col gap-1.5",
                tiempoCritico
                  ? "border-[var(--estado-error-fuerte)] bg-[var(--superficie-error-sutil)]"
                  : "border-[#8E93A6] bg-white",
              ].join(" ")}
            >
              <div
                className={`flex items-center gap-2 ${
                  tiempoCritico
                    ? "text-[var(--estado-error-fuerte)]"
                    : "text-[var(--brand-primario-fuerte)]"
                }`}
              >
                <ClockIcon size={19} className="shrink-0" />
                <h2 className="text-[16px] font-medium text-[var(--texto-primario)]">
                  Tiempo restante (en vivo)
                </h2>
              </div>
              <p
                className={`text-[30px] font-bold leading-tight tabular-nums ${
                  tiempoCritico
                    ? "text-[var(--estado-error-fuerte)]"
                    : "text-[var(--brand-primario-fuerte)]"
                }`}
              >
                {formatearCronometro(segundosRestantes)} min
              </p>
              <p className="text-[13.5px] text-[var(--texto-primario)]/85">
                Sigue corriendo el tiempo desde el primer inicio.
              </p>
            </div>

            <div className="rounded-[8px] border border-[#8E93A6] bg-white p-4 flex flex-col gap-1.5">
              <div className="flex items-center gap-2 text-[var(--brand-primario-fuerte)]">
                <LogInIcon size={19} className="shrink-0" />
                <h2 className="text-[16px] font-medium text-[var(--texto-primario)]">
                  Ingresos utilizados
                </h2>
              </div>
              <p className="text-[30px] font-bold leading-tight text-[var(--brand-primario-fuerte)] tabular-nums">
                {datos.accesosUtilizados} de {datos.cantMaxAccesos} accesos
              </p>
              <p className="text-[13.5px] text-[var(--texto-primario)]/85">
                Al continuar consumirá el ingreso {proximoIngreso} de{" "}
                {datos.cantMaxAccesos}.
                {esUltimoIngreso && (
                  <span className="font-semibold text-[var(--estado-advertencia-fuerte)]">
                    {" "}
                    Será su último ingreso disponible.
                  </span>
                )}
              </p>
            </div>
          </div>

          {/* Recordemos... (configurable desde ConfiguracionGeneral) */}
          <div className="rounded-[8px] bg-[#F3F3F5] border border-[#E1E2E8] p-4 sm:p-5 space-y-2.5">
            <h2 className="text-[16px] font-semibold text-[var(--texto-primario)]">
              Recordemos...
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
        </div>

        {/* Barra de acciones */}
        <div className="border-t border-[#9FA3B0] bg-white px-5 sm:px-6 py-4 flex flex-wrap items-center justify-between gap-3">
          <Button variant="secondary" onClick={onCancelar} disabled={reanudando}>
            Cancelar
          </Button>

          <div className="flex flex-col items-end gap-1">
            <HoldConfirmButton
              variant="primary"
              durationMs={1500}
              loading={reanudando}
              loadingLabel="Reanudando..."
              disabled={segundosRestantes <= 0}
              onConfirm={onContinuar}
              onShortClick={handleShortClick}
            >
              Continuar
            </HoldConfirmButton>
            <span
              aria-live="polite"
              className={`text-[12px] transition-colors ${
                mostrarHintHold
                  ? "font-semibold text-[var(--estado-advertencia-fuerte)]"
                  : "text-[var(--texto-secundario)]"
              }`}
            >
              Mantenga presionado 1,5 s para confirmar
            </span>
          </div>
        </div>
      </section>
    </div>
  );
}
