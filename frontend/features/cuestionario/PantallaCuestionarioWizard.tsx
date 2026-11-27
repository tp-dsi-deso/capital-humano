"use client";

import React, { useEffect, useMemo, useRef, useState } from "react";
import {
  Button,
  CheckCircleEmptyIcon,
  CheckCircleSelectedIcon,
  ClockIcon,
  ConfirmModal,
} from "@/components/ui";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import type { BloquePreguntasDTO, RespuestaDTO } from "@/types/cuestionario";
import { BloquesStepper } from "./BloquesStepper";
import { HoldConfirmButton } from "./HoldConfirmButton";
import {
  formatearCronometro,
  guardarBorradorBloque,
  leerBorradorBloque,
} from "./cuestionarioUtils";

export interface PantallaCuestionarioWizardProps {
  bloque: BloquePreguntasDTO;
  enviando: boolean;
  mostrarModalSalir: boolean;
  onAbrirModalSalir: () => void;
  onCerrarModalSalir: () => void;
  onConfirmarSalir: () => void;
  onEnviarBloque: (respuestas: RespuestaDTO[]) => void;
  onTiempoAgotado: () => void;
}

/**
 * Pantallas 02 y 02.1: Resolución por bloques con barra inferior fija,
 * cronómetro en vivo, validación de preguntas obligatorias (6.A),
 * confirmación sostenida (1,5 s) al avanzar y modal de salida.
 */
export function PantallaCuestionarioWizard({
  bloque,
  enviando,
  mostrarModalSalir,
  onAbrirModalSalir,
  onCerrarModalSalir,
  onConfirmarSalir,
  onEnviarBloque,
  onTiempoAgotado,
}: PantallaCuestionarioWizardProps) {
  const [selecciones, setSelecciones] = useState<Record<number, number>>(() =>
    leerBorradorBloque(bloque.cuestionarioId, bloque.numeroBloque)
  );
  const [preguntasFaltantes, setPreguntasFaltantes] = useState<Set<number>>(
    () => new Set()
  );
  const [segundosRestantes, setSegundosRestantes] = useState<number>(
    Math.max(0, bloque.tiempoRestanteSegundos)
  );
  const [mostrarHintHold, setMostrarHintHold] = useState(false);

  const preguntaRefs = useRef<Record<number, HTMLDivElement | null>>({});
  const expiracionDisparadaRef = useRef(false);
  const hintTimeoutRef = useRef<number | null>(null);
  const salidaConfirmadaRef = useRef(false);

  // Al cambiar de bloque, restaurar borrador (si recargó) o limpiar selecciones y subir al inicio
  useEffect(() => {
    setSelecciones(
      leerBorradorBloque(bloque.cuestionarioId, bloque.numeroBloque)
    );
    setPreguntasFaltantes(new Set());
    setMostrarHintHold(false);
    if (typeof window !== "undefined") {
      window.scrollTo({ top: 0, behavior: "smooth" });
    }
  }, [bloque.cuestionarioId, bloque.numeroBloque]);

  // Cronómetro en vivo anclado al tiempo devuelto por el servidor
  useEffect(() => {
    expiracionDisparadaRef.current = false;
    const inicial = Math.max(0, bloque.tiempoRestanteSegundos);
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
  }, [
    bloque.cuestionarioId,
    bloque.numeroBloque,
    bloque.tiempoRestanteSegundos,
    onTiempoAgotado,
  ]);

  // Aviso nativo del navegador al cerrar/recargar pestaña mientras responde
  useEffect(() => {
    const handleBeforeUnload = (e: BeforeUnloadEvent) => {
      if (salidaConfirmadaRef.current) return;
      e.preventDefault();
      e.returnValue = "";
    };
    window.addEventListener("beforeunload", handleBeforeUnload);
    return () => {
      window.removeEventListener("beforeunload", handleBeforeUnload);
    };
  }, []);

  useEffect(() => {
    return () => {
      if (hintTimeoutRef.current !== null) {
        window.clearTimeout(hintTimeoutRef.current);
      }
    };
  }, []);

  const esUltimoBloque = bloque.numeroBloque >= bloque.totalBloques;
  const bloquesCompletados = Math.max(0, bloque.numeroBloque - 1);
  const ingresosRestantes = Math.max(
    0,
    bloque.cantMaxAccesos - bloque.accesoActual
  );
  const tiempoCritico = segundosRestantes <= 300;

  const todasRespondidas = useMemo(
    () =>
      bloque.preguntas.length > 0 &&
      bloque.preguntas.every((p) => selecciones[p.idPregunta] !== undefined),
    [bloque.preguntas, selecciones]
  );

  const seleccionarOpcion = (idPregunta: number, idOpcion: number) => {
    if (enviando) return;
    setSelecciones((prev) => {
      const next = { ...prev, [idPregunta]: idOpcion };
      guardarBorradorBloque(bloque.cuestionarioId, bloque.numeroBloque, next);
      return next;
    });
    setPreguntasFaltantes((prev) => {
      if (!prev.has(idPregunta)) return prev;
      const next = new Set(prev);
      next.delete(idPregunta);
      return next;
    });
  };

  // Flujo alternativo 6.A: marcar preguntas faltantes y desplazar a la primera
  const handleValidarFaltantes = () => {
    const faltantes = bloque.preguntas
      .filter((p) => selecciones[p.idPregunta] === undefined)
      .map((p) => p.idPregunta);

    if (faltantes.length === 0) return;

    setPreguntasFaltantes(new Set(faltantes));
    emitirAlertaSonoraSuave();

    const primerId = faltantes[0];
    const nodo = preguntaRefs.current[primerId];
    if (nodo) {
      nodo.scrollIntoView({ behavior: "smooth", block: "center" });
      const primerRadio = nodo.querySelector<HTMLButtonElement>(
        'button[role="radio"]'
      );
      primerRadio?.focus({ preventScroll: true });
    }
  };

  const handleShortClick = () => {
    setMostrarHintHold(true);
    if (hintTimeoutRef.current !== null) {
      window.clearTimeout(hintTimeoutRef.current);
    }
    hintTimeoutRef.current = window.setTimeout(() => {
      setMostrarHintHold(false);
    }, 3200);
  };

  const handleConfirmarAvance = () => {
    if (!todasRespondidas) {
      handleValidarFaltantes();
      return;
    }
    const payload: RespuestaDTO[] = bloque.preguntas.map((p) => ({
      idPregunta: p.idPregunta,
      idOpcion: selecciones[p.idPregunta],
    }));
    onEnviarBloque(payload);
  };

  const handleConfirmarSalir = () => {
    salidaConfirmadaRef.current = true;
    onConfirmarSalir();
  };

  return (
    <>
      <div className="flex-1 flex flex-col justify-between">
        <div className="mx-auto w-full max-w-[820px] px-4 sm:px-6 pt-5 pb-10 flex flex-col gap-5">
          {/* Barra superior flotante de progreso de bloques */}
          <div className="rounded-[8px] border border-[#7C8296] bg-white px-5 py-3.5 shadow-[0_3px_10px_rgba(37,46,78,0.10)]">
            <BloquesStepper
              totalBloques={bloque.totalBloques}
              bloquesCompletados={bloquesCompletados}
              bloqueActivo={bloque.numeroBloque}
              atenuarCompletados
            />
          </div>

          {/* Tarjeta principal de preguntas del bloque */}
          <section
            key={`bloque-${bloque.numeroBloque}`}
            className="rounded-[6px] border border-[#7C8296] bg-white px-5 sm:px-7 py-6 shadow-[0_3px_10px_rgba(37,46,78,0.10)] animate-step-forward"
          >
            <div className="divide-y divide-[#9FA3B0]/70">
              {bloque.preguntas.map((pregunta, idx) => {
                const opcionElegida = selecciones[pregunta.idPregunta];
                const estaFaltante = preguntasFaltantes.has(
                  pregunta.idPregunta
                );
                const numeroVisible =
                  pregunta.numeroCorrelativo > 0
                    ? pregunta.numeroCorrelativo
                    : bloque.numeroPreguntaInicial + idx;

                return (
                  <div
                    key={pregunta.idPregunta}
                    ref={(el) => {
                      preguntaRefs.current[pregunta.idPregunta] = el;
                    }}
                    className={[
                      idx === 0 ? "pb-6" : "py-6",
                      idx === bloque.preguntas.length - 1 && idx > 0
                        ? "pb-1"
                        : "",
                    ].join(" ")}
                  >
                    <div
                      className={[
                        "rounded-[8px] transition-colors",
                        estaFaltante
                          ? "border border-[var(--estado-error-fuerte)] bg-[var(--superficie-error-sutil)]/55 p-3.5 -mx-3.5"
                          : "",
                      ].join(" ")}
                    >
                      <div className="flex flex-wrap items-center justify-between gap-2 mb-1.5">
                        <h2 className="text-[16px] font-bold text-[var(--texto-primario)]">
                          Pregunta {numeroVisible} de {bloque.totalPreguntas}
                        </h2>
                        {estaFaltante && (
                          <span
                            role="alert"
                            className="text-[12.5px] font-semibold text-[var(--estado-error-fuerte)]"
                          >
                            Seleccione una opción para continuar
                          </span>
                        )}
                      </div>

                      <p className="text-[15.5px] leading-relaxed text-[var(--texto-primario)] mb-4">
                        {pregunta.enunciado}
                      </p>

                      <div
                        role="radiogroup"
                        aria-label={`Opciones de la pregunta ${numeroVisible}`}
                        className="flex flex-col gap-2.5"
                      >
                        {pregunta.opciones.map((opcion) => {
                          const seleccionada =
                            opcionElegida === opcion.idOpcion;
                          return (
                            <button
                              key={opcion.idOpcion}
                              type="button"
                              role="radio"
                              aria-checked={seleccionada}
                              disabled={enviando}
                              onClick={() =>
                                seleccionarOpcion(
                                  pregunta.idPregunta,
                                  opcion.idOpcion
                                )
                              }
                              className={[
                                "w-full flex items-center gap-3 rounded-[8px] px-4 py-3 text-left text-[15px] transition-all cursor-pointer select-none",
                                seleccionada
                                  ? "border-2 border-[var(--estado-exito-fuerte)] bg-[#EEF4F0] text-[var(--estado-exito-fuerte)] font-medium shadow-[0_1px_4px_rgba(61,105,83,0.12)]"
                                  : "border border-[#A6A9B6] bg-white text-[var(--texto-primario)] hover:border-[var(--brand-primario-fuerte)] hover:bg-[#F7F8FA]",
                                enviando ? "opacity-75 cursor-wait" : "",
                              ].join(" ")}
                            >
                              {seleccionada ? (
                                <CheckCircleSelectedIcon
                                  size={20}
                                  className="text-[var(--estado-exito-fuerte)] shrink-0"
                                />
                              ) : (
                                <CheckCircleEmptyIcon
                                  size={20}
                                  className="text-[var(--brand-primario-fuerte)]/80 shrink-0"
                                />
                              )}
                              <span className="leading-snug">
                                {opcion.descripcion}
                              </span>
                            </button>
                          );
                        })}
                      </div>
                    </div>
                  </div>
                );
              })}
            </div>
          </section>
        </div>

        {/* Barra inferior fija */}
        <footer className="sticky bottom-0 z-20 w-full bg-white border-t border-[#8E93A6] shadow-[0_-2px_10px_rgba(37,46,78,0.08)]">
          <div className="mx-auto max-w-[1440px] px-4 sm:px-8 py-3.5 grid grid-cols-1 md:grid-cols-[1fr_auto_1fr] items-center gap-3">
            {/* Izquierda: Salir */}
            <div className="flex justify-start">
              <Button
                variant="secondary"
                onClick={onAbrirModalSalir}
                disabled={enviando}
              >
                Salir
              </Button>
            </div>

            {/* Centro: Cronómetro + advertencia de irreversibilidad */}
            <div className="flex flex-col items-center text-center gap-0.5">
              <div
                className={`inline-flex items-center gap-2 text-[17px] font-bold tabular-nums ${
                  tiempoCritico
                    ? "text-[var(--estado-error-fuerte)]"
                    : "text-[var(--texto-primario)]"
                }`}
              >
                <ClockIcon size={20} />
                <span>{formatearCronometro(segundosRestantes)} restantes</span>
              </div>
              <p className="text-[13px] text-[var(--texto-primario)]/85">
                Al avanzar no podrá modificar ni revisar las respuestas de este
                bloque.
              </p>
              {mostrarHintHold && (
                <p
                  role="status"
                  className="text-[12.5px] font-semibold text-[var(--estado-advertencia-fuerte)]"
                >
                  Mantenga presionado el botón durante 1,5 segundos para
                  confirmar el envío del bloque.
                </p>
              )}
            </div>

            {/* Derecha: Siguiente bloque / Finalizar cuestionario (hold 1,5 s) */}
            <div className="flex justify-end">
              <HoldConfirmButton
                variant={esUltimoBloque ? "success" : "primary"}
                durationMs={1500}
                softDisabled={!todasRespondidas}
                loading={enviando}
                loadingLabel={
                  esUltimoBloque ? "Finalizando..." : "Guardando..."
                }
                disabled={segundosRestantes <= 0}
                onConfirm={handleConfirmarAvance}
                onSoftDisabledClick={handleValidarFaltantes}
                onShortClick={handleShortClick}
              >
                {esUltimoBloque
                  ? "Finalizar cuestionario"
                  : "Siguiente bloque"}
              </HoldConfirmButton>
            </div>
          </div>
        </footer>
      </div>

      {/* Modal 02.1: Salir del cuestionario */}
      <ConfirmModal
        open={mostrarModalSalir}
        title="Salir del cuestionario"
        message={
          ingresosRestantes > 0 ? (
            <p>
              Está por salir del cuestionario, por lo que las respuestas de este
              bloque no se guardarán. Si sale, le{" "}
              {ingresosRestantes === 1 ? "quedará" : "quedarán"}{" "}
              <strong>
                {ingresosRestantes}{" "}
                {ingresosRestantes === 1 ? "ingreso" : "ingresos"} más
              </strong>{" "}
              y el tiempo seguirá transcurriendo. ¿Está seguro?
            </p>
          ) : (
            <p>
              Está por salir del cuestionario, por lo que las respuestas de este
              bloque no se guardarán.{" "}
              <strong className="text-[var(--estado-error-fuerte)]">
                Ya utilizó el último ingreso disponible ({bloque.accesoActual} de{" "}
                {bloque.cantMaxAccesos})
              </strong>
              : si sale ahora no podrá volver a ingresar y el cuestionario
              quedará registrado como incompleto. ¿Está seguro?
            </p>
          )
        }
        cancelLabel="Cancelar"
        confirmLabel="Confirmar"
        confirmVariant={ingresosRestantes === 0 ? "danger" : "primary"}
        onCancel={onCerrarModalSalir}
        onConfirm={handleConfirmarSalir}
      />
    </>
  );
}
