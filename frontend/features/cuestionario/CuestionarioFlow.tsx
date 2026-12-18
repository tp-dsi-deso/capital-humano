"use client";

import React, { useCallback, useEffect, useRef, useState } from "react";
import { useRouter } from "next/navigation";
import {
  AlertCircleIcon,
  Button,
  FeedbackModal,
  LoadingState,
} from "@/components/ui";
import { ApiNegocioError } from "@/lib/apiClient";
import { limpiarSesionCandidato } from "@/lib/authSession";
import { cerrarSesion } from "@/services/authService";
import {
  CuestionarioCerradoApiError,
  evaluarEstadoSesion,
  guardarRespuestasBloque,
  iniciarCuestionario,
  obtenerBloqueActual,
  reanudarCuestionario,
  registrarExpiracion,
} from "@/services/cuestionarioService";
import type {
  BloquePreguntasDTO,
  CuestionarioCerradoDTO,
  CuestionarioFinalizadoDTO,
  CuestionarioHeaderInfo,
  InstruccionesCuestionarioDTO,
  RespuestaDTO,
  ResumenReanudacionDTO,
} from "@/types/cuestionario";
import { NavbarCandidato } from "./NavbarCandidato";
import { PantallaCuestionarioCerrado } from "./PantallaCuestionarioCerrado";
import { PantallaCuestionarioFinalizado } from "./PantallaCuestionarioFinalizado";
import { PantallaCuestionarioWizard } from "./PantallaCuestionarioWizard";
import { PantallaInstruccionesCuestionario } from "./PantallaInstruccionesCuestionario";
import { PantallaReanudacionCuestionario } from "./PantallaReanudacionCuestionario";
import {
  limpiarSesionBloqueActiva,
  marcarSesionBloqueActiva,
  tieneSesionBloqueActiva,
} from "./cuestionarioUtils";

type EstadoVista =
  | { kind: "cargando" }
  | { kind: "error"; mensaje: string; noEncontrado?: boolean }
  | { kind: "instrucciones"; datos: InstruccionesCuestionarioDTO }
  | { kind: "reanudacion"; datos: ResumenReanudacionDTO }
  | { kind: "bloque"; datos: BloquePreguntasDTO }
  | { kind: "cerrado"; datos: CuestionarioCerradoDTO }
  | { kind: "finalizado"; datos: CuestionarioFinalizadoDTO };

export interface CuestionarioFlowProps {
  cuestionarioId: number;
}

/**
 * Orquestador completo de la sesión de cuestionario de un candidato.
 * Maneja la carga inicial, recuperación ante F5 sin consumir un nuevo ingreso,
 * avance irreversible bloque a bloque, vencimiento en vivo y pantallas de cierre.
 */
export function CuestionarioFlow({ cuestionarioId }: CuestionarioFlowProps) {
  const router = useRouter();
  const [vista, setVista] = useState<EstadoVista>({ kind: "cargando" });
  const [procesando, setProcesando] = useState(false);
  const [mostrarModalSalir, setMostrarModalSalir] = useState(false);
  const [errorAccion, setErrorAccion] = useState<string | null>(null);

  const expirandoRef = useRef(false);
  const cerrandoRef = useRef(false);

  const manejarSesionExpirada = useCallback(
    (err: unknown): boolean => {
      if (err instanceof ApiNegocioError && err.status === 401) {
        limpiarSesionBloqueActiva(cuestionarioId);
        limpiarSesionCandidato();
        setMostrarModalSalir(false);
        router.replace("/?sesionCerrada=expirada");
        return true;
      }
      return false;
    },
    [cuestionarioId, router]
  );

  const cargarEstadoInicial = useCallback(async () => {
    setVista({ kind: "cargando" });
    setErrorAccion(null);

    // Si el candidato ya estaba dentro de un bloque en esta pestaña (ej. presionó F5),
    // se recupera  el bloque actual sin consumir otro ingreso.
    if (tieneSesionBloqueActiva(cuestionarioId)) {
      try {
        const bloque = await obtenerBloqueActual(cuestionarioId);
        setVista({ kind: "bloque", datos: bloque });
        return;
      } catch (err) {
        if (manejarSesionExpirada(err)) return;
        if (err instanceof CuestionarioCerradoApiError) {
          limpiarSesionBloqueActiva(cuestionarioId);
          setVista({ kind: "cerrado", datos: err.cierre });
          return;
        }
        // Si el estado ya cambió (p. ej. no está EN_PROCESO), se limpia el flag y se consulta estado-sesion.
        limpiarSesionBloqueActiva(cuestionarioId);
      }
    }

    try {
      const sesion = await evaluarEstadoSesion(cuestionarioId);
      if (sesion.tipo === "INSTRUCCIONES" && sesion.instrucciones) {
        setVista({ kind: "instrucciones", datos: sesion.instrucciones });
      } else if (sesion.tipo === "REANUDACION" && sesion.resumenReanudacion) {
        setVista({ kind: "reanudacion", datos: sesion.resumenReanudacion });
      } else if (sesion.tipo === "CERRADO" && sesion.cierre) {
        limpiarSesionBloqueActiva(cuestionarioId);
        setVista({ kind: "cerrado", datos: sesion.cierre });
      } else {
        setVista({
          kind: "error",
          mensaje: "El servidor devolvió un estado de sesión incompleto.",
        });
      }
    } catch (err) {
      if (manejarSesionExpirada(err)) return;
      if (err instanceof CuestionarioCerradoApiError) {
        limpiarSesionBloqueActiva(cuestionarioId);
        setVista({ kind: "cerrado", datos: err.cierre });
        return;
      }
      if (err instanceof ApiNegocioError) {
        setVista({
          kind: "error",
          mensaje: err.message,
          noEncontrado: err.status === 404,
        });
        return;
      }
      setVista({
        kind: "error",
        mensaje:
          err instanceof Error
            ? err.message
            : "Ocurrió un error al cargar el cuestionario.",
      });
    }
  }, [cuestionarioId, manejarSesionExpirada]);

  useEffect(() => {
    void cargarEstadoInicial();
  }, [cargarEstadoInicial]);

  const cerrarSesionYVolverAlSelector = useCallback(async () => {
    if (cerrandoRef.current) return;
    cerrandoRef.current = true;
    limpiarSesionBloqueActiva(cuestionarioId);
    limpiarSesionCandidato();
    setMostrarModalSalir(false);
    try {
      await cerrarSesion();
    } catch {
      // Aunque falle la red, limpiamos la sesión local y volvemos al login.
    } finally {
      router.replace("/?sesionCerrada=candidato");
    }
  }, [cuestionarioId, router]);

  const handleSolicitarCerrarSesionDesdeNavbar = () => {
    if (vista.kind === "bloque") {
      setMostrarModalSalir(true);
      return;
    }
    void cerrarSesionYVolverAlSelector();
  };

  const handleComenzar = async () => {
    setProcesando(true);
    setErrorAccion(null);
    try {
      const primerBloque = await iniciarCuestionario(cuestionarioId);
      marcarSesionBloqueActiva(cuestionarioId);
      setVista({ kind: "bloque", datos: primerBloque });
    } catch (err) {
      if (manejarSesionExpirada(err)) return;
      if (err instanceof CuestionarioCerradoApiError) {
        limpiarSesionBloqueActiva(cuestionarioId);
        setVista({ kind: "cerrado", datos: err.cierre });
      } else {
        setErrorAccion(
          err instanceof Error
            ? err.message
            : "No se pudo iniciar el cuestionario. Intente nuevamente.",
        );
      }
    } finally {
      setProcesando(false);
    }
  };

  const handleReanudar = async () => {
    setProcesando(true);
    setErrorAccion(null);
    try {
      const bloque = await reanudarCuestionario(cuestionarioId);
      marcarSesionBloqueActiva(cuestionarioId);
      setVista({ kind: "bloque", datos: bloque });
    } catch (err) {
      if (manejarSesionExpirada(err)) return;
      if (err instanceof CuestionarioCerradoApiError) {
        limpiarSesionBloqueActiva(cuestionarioId);
        setVista({ kind: "cerrado", datos: err.cierre });
      } else {
        setErrorAccion(
          err instanceof Error
            ? err.message
            : "No se pudo reanudar el cuestionario. Intente nuevamente.",
        );
      }
    } finally {
      setProcesando(false);
    }
  };

  const handleEnviarBloque = async (respuestas: RespuestaDTO[]) => {
    if (vista.kind !== "bloque") return;
    setProcesando(true);
    setErrorAccion(null);
    try {
      const resultado = await guardarRespuestasBloque(
        cuestionarioId,
        vista.datos.numeroBloque,
        respuestas,
      );
      if (resultado.finalizado && resultado.resumenFinalizacion) {
        limpiarSesionBloqueActiva(cuestionarioId);
        setVista({ kind: "finalizado", datos: resultado.resumenFinalizacion });
      } else if (resultado.siguienteBloque) {
        setVista({ kind: "bloque", datos: resultado.siguienteBloque });
      } else {
        setErrorAccion(
          "No se recibió el siguiente bloque desde el servidor. Intente recargar.",
        );
      }
    } catch (err) {
      if (manejarSesionExpirada(err)) return;
      if (err instanceof CuestionarioCerradoApiError) {
        limpiarSesionBloqueActiva(cuestionarioId);
        setVista({ kind: "cerrado", datos: err.cierre });
      } else {
        setErrorAccion(
          err instanceof Error
            ? err.message
            : "No se pudieron registrar las respuestas. Intente nuevamente.",
        );
      }
    } finally {
      setProcesando(false);
    }
  };

  const handleTiempoAgotado = useCallback(async () => {
    if (expirandoRef.current) return;
    expirandoRef.current = true;
    setProcesando(true);
    try {
      const cierre = await registrarExpiracion(cuestionarioId);
      limpiarSesionBloqueActiva(cuestionarioId);
      setMostrarModalSalir(false);
      setVista({ kind: "cerrado", datos: cierre });
    } catch (err) {
      if (manejarSesionExpirada(err)) return;
      if (err instanceof CuestionarioCerradoApiError) {
        limpiarSesionBloqueActiva(cuestionarioId);
        setMostrarModalSalir(false);
        setVista({ kind: "cerrado", datos: err.cierre });
      } else {
        // Si falló /expirar (p. ej. ya estaba cerrado), reevaluamos estado-sesion.
        await cargarEstadoInicial();
      }
    } finally {
      setProcesando(false);
      expirandoRef.current = false;
    }
  }, [cuestionarioId, cargarEstadoInicial, manejarSesionExpirada]);

  // Contexto visible en la barra del candidato
  const headerInfo: CuestionarioHeaderInfo | null = (() => {
    switch (vista.kind) {
      case "instrucciones":
      case "reanudacion":
      case "bloque":
      case "cerrado":
      case "finalizado":
        return {
          candidatoNombre: vista.datos.candidatoNombre,
          puestoNombre: vista.datos.puestoNombre,
          empresaNombre: vista.datos.empresaNombre,
          tipoDocumento: vista.datos.tipoDocumento,
          nroDocumento: vista.datos.nroDocumento,
        };
      default:
        return null;
    }
  })();

  return (
    <div className="min-h-screen flex flex-col bg-cuestionario-neutral">
      <NavbarCandidato
        header={headerInfo}
        onSolicitarCerrarSesion={handleSolicitarCerrarSesionDesdeNavbar}
      />

      {vista.kind === "bloque" ? (
        <PantallaCuestionarioWizard
          bloque={vista.datos}
          enviando={procesando}
          mostrarModalSalir={mostrarModalSalir}
          onAbrirModalSalir={() => setMostrarModalSalir(true)}
          onCerrarModalSalir={() => setMostrarModalSalir(false)}
          onConfirmarSalir={cerrarSesionYVolverAlSelector}
          onEnviarBloque={handleEnviarBloque}
          onTiempoAgotado={handleTiempoAgotado}
        />
      ) : (
        <main className="flex-1 w-full px-4 sm:px-6 py-6 sm:py-8 flex flex-col">
          {vista.kind === "cargando" && (
            <LoadingState
              variant="card"
              title={`Cargando cuestionario...`}
              subtitle="Verificando el estado de su evaluación."
            />
          )}

          {vista.kind === "error" && (
            <div className="mx-auto my-auto w-full max-w-[560px] rounded-[8px] border-2 border-[var(--estado-error-fuerte)] bg-white p-7 shadow-[var(--sombra-tarjeta)] flex flex-col gap-4">
              <div className="flex items-center gap-3 text-[var(--estado-error-fuerte)]">
                <AlertCircleIcon size={24} className="shrink-0" />
                <h1 className="text-[20px] font-bold text-[var(--texto-primario)]">
                  {vista.noEncontrado
                    ? "Cuestionario no encontrado"
                    : "No se pudo cargar el cuestionario"}
                </h1>
              </div>

              <div className="rounded-[6px] bg-[var(--superficie-secundaria)] px-4 py-3 text-[15px] text-[var(--texto-primario)]">
                {vista.mensaje}
              </div>

              <div className="flex flex-wrap items-center justify-end gap-3 pt-1">
                <Button
                  variant="secondary"
                  onClick={() => void cerrarSesionYVolverAlSelector()}
                >
                  Volver al inicio de sesión
                </Button>
                {!vista.noEncontrado && (
                  <Button variant="primary" onClick={cargarEstadoInicial}>
                    Reintentar
                  </Button>
                )}
              </div>
            </div>
          )}

          {vista.kind === "instrucciones" && (
            <PantallaInstruccionesCuestionario
              datos={vista.datos}
              iniciando={procesando}
              onComenzar={handleComenzar}
              onCancelar={cerrarSesionYVolverAlSelector}
            />
          )}

          {vista.kind === "reanudacion" && (
            <PantallaReanudacionCuestionario
              datos={vista.datos}
              reanudando={procesando}
              onContinuar={handleReanudar}
              onCancelar={cerrarSesionYVolverAlSelector}
              onTiempoAgotado={handleTiempoAgotado}
            />
          )}

          {vista.kind === "cerrado" && (
            <PantallaCuestionarioCerrado
              cierre={vista.datos}
              onFinalizarSesion={cerrarSesionYVolverAlSelector}
            />
          )}

          {vista.kind === "finalizado" && (
            <PantallaCuestionarioFinalizado
              resumen={vista.datos}
              onFinalizarSesion={cerrarSesionYVolverAlSelector}
            />
          )}
        </main>
      )}

      <FeedbackModal
        open={Boolean(errorAccion)}
        variant="error"
        title="No se pudo completar la operación"
        message={errorAccion || ""}
        onClose={() => setErrorAccion(null)}
      />
    </div>
  );
}
