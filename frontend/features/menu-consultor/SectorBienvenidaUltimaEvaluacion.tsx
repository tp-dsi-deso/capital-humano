"use client";

import React, { useCallback, useEffect, useRef, useState } from "react";
import {
  AlertCircleIcon,
  CheckIcon,
  ClearXIcon,
  LoadingState,
  SpinnerStatusIcon,
  UserIcon,
} from "@/components/ui";
import type { EstadoCuestionario } from "@/types/cuestionario";
import type {
  CandidatoEstadoEvaluacionResponseDTO,
  UltimaEvaluacionConsultorResponseDTO,
} from "@/types/evaluacion";

export interface SectorBienvenidaUltimaEvaluacionProps {
  consultorNombre: string;
  ultimaEvaluacion: UltimaEvaluacionConsultorResponseDTO | null;
  cargando: boolean;
  error: string | null;
  onReintentar: () => void;
  onVerOrdenMerito: (puestoId: number, evaluacionId: number) => void;
}

const INTERVALO_ROTACION_MS = 4400;
const DURACION_TRANSICION_MS = 760;

/**
 * Formatea la fecha actual en español argentino (ej. "Hoy es lunes, 7 de diciembre de 2026").
 */
function formatearFechaActual(): string {
  const formateador = new Intl.DateTimeFormat("es-AR", {
    weekday: "long",
    day: "numeric",
    month: "long",
    year: "numeric",
  });
  return `Hoy es ${formateador.format(new Date()).toLowerCase()}`;
}

/**
 * Devuelve ícono, etiqueta y clase cromática correspondientes al estado efectivo
 * del cuestionario del candidato.
 */
function obtenerEstiloEstado(estado: EstadoCuestionario): {
  etiqueta: string;
  textClass: string;
  icono: React.ReactNode;
} {
  switch (estado) {
    case "ACTIVO":
      return {
        etiqueta: "Activo",
        textClass: "text-[var(--texto-secundario)]",
        icono: (
          <span
            className="inline-block h-3.5 w-3.5 rounded-full bg-[var(--texto-secundario)] shrink-0"
            aria-hidden="true"
          />
        ),
      };
    case "EN_PROCESO":
      return {
        etiqueta: "Cuestionario en proceso...",
        textClass: "text-[var(--brand-primario-fuerte)]",
        icono: (
          <SpinnerStatusIcon
            size={17}
            className="text-[var(--brand-primario-fuerte)] animate-spin shrink-0"
          />
        ),
      };
    case "COMPLETO":
      return {
        etiqueta: "¡Cuestionario completado!",
        textClass: "text-[var(--estado-exito-fuerte)]",
        icono: (
          <CheckIcon
            size={17}
            className="text-[var(--estado-exito-fuerte)] shrink-0"
          />
        ),
      };
    case "INCOMPLETO":
      return {
        etiqueta: "Incompleto",
        textClass: "text-[var(--estado-advertencia-fuerte)]",
        icono: (
          <AlertCircleIcon
            size={17}
            className="text-[var(--estado-advertencia-fuerte)] shrink-0"
          />
        ),
      };
    case "SIN_CONTESTAR":
      return {
        etiqueta: "Vencido",
        textClass: "text-[var(--estado-error-fuerte)]",
        icono: (
          <ClearXIcon
            size={14}
            className="text-[var(--estado-error-fuerte)] shrink-0"
          />
        ),
      };
  }
}

/**
 * Renderiza el contenido interno de una tarjeta individual de candidato.
 */
function ContenidoTarjetaCandidato({
  candidato,
}: {
  candidato: CandidatoEstadoEvaluacionResponseDTO;
}) {
  const estilo = obtenerEstiloEstado(candidato.estado);

  return (
    <div className="flex flex-col gap-1.5">
      <div className="flex items-center gap-2.5 min-w-0">
        <UserIcon size={18} className="text-[var(--texto-primario)] shrink-0" />
        <span className="truncate text-[15px] font-bold text-[var(--texto-primario)]">
          {candidato.nombre} {candidato.apellido}
        </span>
      </div>
      <div className="flex items-center gap-2.5 pl-[1px] min-w-0">
        <span className="inline-flex w-[18px] items-center justify-center shrink-0">
          {estilo.icono}
        </span>
        <span
          className={`truncate text-[14px] font-medium ${estilo.textClass}`}
        >
          {estilo.etiqueta}
        </span>
      </div>
    </div>
  );
}

/**
 * Pila animada de candidatos: muestra la tarjeta frontal y la siguiente detrás,
 * rota automáticamente, pausa al pasar el mouse y avanza al hacer clic.
 */
function PilaAnimadaCandidatos({
  evaluacionId,
  candidatos,
}: {
  evaluacionId: number;
  candidatos: CandidatoEstadoEvaluacionResponseDTO[];
}) {
  // Contador creciente de turnos para mantener claves React estables entre transiciones.
  const [paso, setPaso] = useState(0);
  const [animando, setAnimando] = useState(false);
  const [pausado, setPausado] = useState(false);

  const animandoRef = useRef(false);
  const timeoutRef = useRef<number | null>(null);

  const total = candidatos.length;

  const limpiarTimeout = useCallback(() => {
    if (timeoutRef.current !== null) {
      window.clearTimeout(timeoutRef.current);
      timeoutRef.current = null;
    }
  }, []);

  useEffect(() => {
    limpiarTimeout();
    animandoRef.current = false;
    setPaso(0);
    setAnimando(false);
  }, [evaluacionId, total, limpiarTimeout]);

  useEffect(() => {
    return () => limpiarTimeout();
  }, [limpiarTimeout]);

  const avanzar = useCallback(() => {
    if (total <= 1 || animandoRef.current) {
      return;
    }

    const reduceMotion =
      typeof window !== "undefined" &&
      window.matchMedia("(prefers-reduced-motion: reduce)").matches;

    if (reduceMotion) {
      setPaso((prev) => prev + 1);
      return;
    }

    animandoRef.current = true;
    setAnimando(true);
    limpiarTimeout();

    timeoutRef.current = window.setTimeout(() => {
      setPaso((prev) => prev + 1);
      setAnimando(false);
      animandoRef.current = false;
      timeoutRef.current = null;
    }, DURACION_TRANSICION_MS);
  }, [total, limpiarTimeout]);

  useEffect(() => {
    if (total <= 1 || pausado) {
      return;
    }
    const intervalId = window.setInterval(() => {
      avanzar();
    }, INTERVALO_ROTACION_MS);

    return () => window.clearInterval(intervalId);
  }, [total, pausado, avanzar]);

  if (total === 0) {
    return (
      <div className="flex h-[138px] items-center justify-center rounded-[10px] border border-dashed border-[var(--borde-suave)] bg-[var(--superficie-primaria)]/70 px-4 text-center text-[13.5px] text-[var(--texto-secundario)]">
        Esta evaluación no posee candidatos asignados.
      </div>
    );
  }

  if (total === 1) {
    return (
      <div className="flex h-[138px] items-center justify-center">
        <div className="w-full max-w-[330px] rounded-[10px] border border-[var(--borde-medio)] bg-[var(--superficie-primaria)] px-4 py-3.5 shadow-[var(--sombra-tarjeta)]">
          <ContenidoTarjetaCandidato candidato={candidatos[0]} />
        </div>
      </div>
    );
  }

  // Tres ranuras lógicas: frente (0), respaldo visible (1) y entrante oculta (2).
  const tarjetasVisibles = [0, 1, 2].map((offset) => {
    const turno = paso + offset;
    const candidato = candidatos[turno % total];
    return { turno, offset, candidato };
  });

  const obtenerEstiloRanura = (offset: number): React.CSSProperties => {
    const curva = "cubic-bezier(0.65, 0, 0.35, 1)";
    const base: React.CSSProperties = {
      transition: `transform ${DURACION_TRANSICION_MS}ms ${curva}, opacity ${DURACION_TRANSICION_MS}ms ${curva}, filter ${DURACION_TRANSICION_MS}ms ${curva}, box-shadow ${DURACION_TRANSICION_MS}ms ${curva}, border-color 180ms ease`,
    };

    if (offset === 0) {
      return animando
        ? {
            ...base,
            zIndex: 3,
            transform: "translate3d(0, -32px, 0) scale(0.96)",
            opacity: 0,
            filter: "blur(2px)",
            boxShadow: "var(--sombra-campo)",
          }
        : {
            ...base,
            zIndex: 3,
            transform: "translate3d(0, 0, 0) scale(1)",
            opacity: 1,
            filter: "blur(0px)",
            boxShadow: "var(--sombra-tarjeta)",
          };
    }

    if (offset === 1) {
      return animando
        ? {
            ...base,
            zIndex: 2,
            transform: "translate3d(0, 0, 0) scale(1)",
            opacity: 1,
            filter: "blur(0px)",
            boxShadow: "var(--sombra-tarjeta)",
          }
        : {
            ...base,
            zIndex: 2,
            transform: "translate3d(0, 58px, 0) scale(0.93)",
            opacity: 0.6,
            filter: "blur(0px)",
            boxShadow: "var(--sombra-campo)",
          };
    }

    return animando
      ? {
          ...base,
          zIndex: 1,
          transform: "translate3d(0, 58px, 0) scale(0.93)",
          opacity: 0.6,
          filter: "blur(0px)",
          boxShadow: "var(--sombra-campo)",
        }
      : {
          ...base,
          zIndex: 1,
          transform: "translate3d(0, 74px, 0) scale(0.86)",
          opacity: 0,
          filter: "blur(0px)",
          boxShadow: "none",
        };
  };

  return (
    <div
      role="button"
      tabIndex={0}
      onClick={avanzar}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          avanzar();
        }
      }}
      onMouseEnter={() => setPausado(true)}
      onMouseLeave={() => setPausado(false)}
      onFocus={() => setPausado(true)}
      onBlur={() => setPausado(false)}
      title="Haga clic para ver el siguiente candidato"
      aria-label={`Estado de candidatos de la última evaluación (${(paso % total) + 1} de ${total}). Haga clic para avanzar al siguiente candidato.`}
      className="group relative isolate mx-auto w-full max-w-[330px] h-[142px] cursor-pointer select-none rounded-[10px]"
    >
      {tarjetasVisibles.map(({ turno, offset, candidato }) => (
        <div
          key={turno}
          style={obtenerEstiloRanura(offset)}
          className={`absolute inset-x-0 top-1 rounded-[10px] border border-[var(--borde-medio)] bg-[var(--superficie-primaria)] px-4 py-3 will-change-transform ${
            offset === 0 && !animando
              ? "group-hover:border-[var(--brand-primario-fuerte)]"
              : ""
          }`}
        >
          <ContenidoTarjetaCandidato candidato={candidato} />
        </div>
      ))}
    </div>
  );
}

/**
 * Fila superior del menú del consultor: tarjeta institucional de bienvenida y
 * resumen de la última evaluación creada por el consultor activo.
 * Si el consultor no posee evaluaciones registradas, la bienvenida ocupa todo el ancho.
 */
export function SectorBienvenidaUltimaEvaluacion({
  consultorNombre,
  ultimaEvaluacion,
  cargando,
  error,
  onReintentar,
  onVerOrdenMerito,
}: SectorBienvenidaUltimaEvaluacionProps) {
  const [fechaHoy, setFechaHoy] = useState("");

  useEffect(() => {
    setFechaHoy(formatearFechaActual());
  }, []);

  const mostrarPanelEvaluacion =
    cargando || Boolean(error) || Boolean(ultimaEvaluacion);
  const faltantes = ultimaEvaluacion
    ? Math.max(
        0,
        ultimaEvaluacion.cantidadTotal - ultimaEvaluacion.cantidadCompletos,
      )
    : 0;

  return (
    <section
      aria-label="Bienvenida y última evaluación"
      className={`grid grid-cols-1 gap-7 items-stretch ${
        mostrarPanelEvaluacion ? "lg:grid-cols-12" : ""
      }`}
    >
      {/* Cartel azul de bienvenida */}
      <div
        className={`rounded-[4px] bg-[var(--brand-primario-fuerte)] text-white px-7 sm:px-9 py-7 sm:py-8 shadow-[var(--sombra-tarjeta)] flex flex-col justify-between gap-8 min-h-[268px] ${
          mostrarPanelEvaluacion ? "lg:col-span-7" : "w-full"
        }`}
      >
        <div className="space-y-4">
          <h1 className="text-[28px] sm:text-[32px] font-bold leading-tight tracking-tight">
            ¡Bienvenido, {consultorNombre}!
          </h1>
          <p className="text-[15px] sm:text-[15.5px] leading-relaxed text-white/90 max-w-[680px]">
            Desde aquí puede administrar las competencias y el banco de
            preguntas de la consultora, configurar los puestos solicitados por
            cada empresa y hacer seguimiento de las evaluaciones.
          </p>
        </div>

        <p className="text-[13px] text-white/90 min-h-[20px]">{fechaHoy}</p>
      </div>

      {/* Panel derecho: última evaluación creada */}
      {mostrarPanelEvaluacion && (
        <div className="lg:col-span-5 flex flex-col justify-between gap-4 py-1">
          {cargando ? (
            <LoadingState
              variant="inline"
              title="Cargando última evaluación..."
              className="flex-1 rounded-[6px] border border-[var(--borde-suave)] bg-[var(--superficie-primaria)]/80 px-6"
            />
          ) : error ? (
            <div className="flex flex-1 flex-col items-center justify-center gap-3 rounded-[6px] border border-[var(--modal-borde-error)] bg-[var(--superficie-error-sutil)] px-6 py-8 text-center">
              <p className="text-[14px] text-[var(--estado-error-fuerte)]">
                {error}
              </p>
              <button
                type="button"
                onClick={onReintentar}
                className="text-[13.5px] font-medium text-[var(--link-fondo-claro)] hover:underline cursor-pointer"
              >
                Reintentar
              </button>
            </div>
          ) : (
            ultimaEvaluacion && (
              <>
                <div className="space-y-1">
                  <p className="italic text-[14px] text-[var(--texto-primario)]">
                    Última evaluación creada...
                  </p>
                  <h2 className="text-[17px] sm:text-[18px] leading-snug text-[var(--texto-primario)]">
                    <span className="font-bold text-[var(--brand-primario-fuerte)]">
                      {ultimaEvaluacion.puestoNombre}
                    </span>{" "}
                    <span className="font-normal">en</span>{" "}
                    <span className="font-bold text-[var(--brand-primario-fuerte)]">
                      {ultimaEvaluacion.empresaNombre}
                    </span>
                  </h2>
                </div>

                <div className="my-1">
                  <PilaAnimadaCandidatos
                    evaluacionId={ultimaEvaluacion.evaluacionId}
                    candidatos={ultimaEvaluacion.candidatos}
                  />
                </div>

                <div className="flex flex-wrap items-center justify-between gap-2 pt-1">
                  <span
                    className="text-[13px] text-[var(--texto-primario)]"
                    title={
                      faltantes === 0
                        ? "Todos los cuestionarios fueron completados"
                        : `${faltantes} ${
                            faltantes === 1
                              ? "cuestionario pendiente"
                              : "cuestionarios pendientes"
                          }`
                    }
                  >
                    {ultimaEvaluacion.cantidadCompletos} de{" "}
                    {ultimaEvaluacion.cantidadTotal} cuestionarios completados
                  </span>

                  <button
                    type="button"
                    onClick={() =>
                      onVerOrdenMerito(
                        ultimaEvaluacion.puestoId,
                        ultimaEvaluacion.evaluacionId,
                      )
                    }
                    className="text-[13px] font-medium text-[var(--link-fondo-claro)] hover:underline cursor-pointer whitespace-nowrap"
                  >
                    Ver orden de mérito →
                  </button>
                </div>
              </>
            )
          )}
        </div>
      )}
    </section>
  );
}
