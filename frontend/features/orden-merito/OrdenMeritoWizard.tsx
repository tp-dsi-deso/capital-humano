"use client";

import React, { useState } from "react";
import { useRouter } from "next/navigation";
import {
  FeedbackModal,
  Navbar,
  PageHeader,
  Stepper,
  type StepItem,
  type FeedbackModalVariant,
} from "@/components/ui";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import {
  calcularOrdenMerito,
  obtenerEvaluacionesPuesto,
} from "@/services/ordenMeritoService";
import type {
  CriteriosBusquedaPuestoOM,
  EvaluacionResumenDTO,
  FiltroEvaluacionPuesto,
  OrdenMeritoDTO,
  PuestoOrdenMeritoDTO,
} from "@/types/ordenMerito";
import { PantallaBusquedaPuestoOrdenMerito } from "./PantallaBusquedaPuestoOrdenMerito";
import { PantallaSeleccionEvaluacionesOrdenMerito } from "./PantallaSeleccionEvaluacionesOrdenMerito";
import { PantallaVisualizacionOrdenMerito } from "./PantallaVisualizacionOrdenMerito";

const STEPS_CU28: StepItem[] = [
  { number: 1, label: "Seleccionar puesto" },
  { number: 2, label: "Elegir evaluaciones" },
  { number: 3, label: "Orden de mérito" },
];

const SUBTITULOS_POR_FASE: Record<1 | 2 | 3, string> = {
  1: "Busque y seleccione un puesto para consultar sus evaluaciones disponibles.",
  2: "Elija una, varias o todas las evaluaciones para consolidar el listado.",
  3: "Revise el ranking de candidatos aptos y no aptos, inspeccione detalles o exporte el reporte.",
};

const CRITERIOS_INICIALES: CriteriosBusquedaPuestoOM = {
  codigo: "",
  nombre: "",
  empresa: "",
  estadosEvaluacion: [],
};

/**
 * Orquestador de 3 pasos para el Caso de Uso 28 (Emitir orden de mérito).
 */
export function OrdenMeritoWizard() {
  const router = useRouter();

  const [fase, setFase] = useState<1 | 2 | 3>(1);
  const [stepAnimClass, setStepAnimClass] = useState("animate-view-enter");

  // Paso 1
  const [criterios, setCriterios] =
    useState<CriteriosBusquedaPuestoOM>(CRITERIOS_INICIALES);
  const [puestos, setPuestos] = useState<PuestoOrdenMeritoDTO[]>([]);
  const [busquedaEjecutada, setBusquedaEjecutada] = useState(false);
  const [estadosAplicados, setEstadosAplicados] = useState<
    FiltroEvaluacionPuesto[]
  >([]);
  const [puestoSeleccionado, setPuestoSeleccionado] =
    useState<PuestoOrdenMeritoDTO | null>(null);
  const [cargandoEvaluaciones, setCargandoEvaluaciones] = useState(false);

  // Paso 2
  const [evaluacionesPuesto, setEvaluacionesPuesto] = useState<
    EvaluacionResumenDTO[]
  >([]);
  const [evaluacionesSeleccionadasIds, setEvaluacionesSeleccionadasIds] =
    useState<number[]>([]);
  const [calculandoOrden, setCalculandoOrden] = useState(false);

  // Paso 3
  const [ordenMerito, setOrdenMerito] = useState<OrdenMeritoDTO | null>(null);

  // Modales
  const [modalFeedback, setModalFeedback] = useState<{
    variant: FeedbackModalVariant;
    title: string;
    message: string;
  } | null>(null);

  const irAFase = (nuevaFase: 1 | 2 | 3) => {
    setStepAnimClass(
      nuevaFase > fase ? "animate-step-forward" : "animate-step-backward",
    );
    setFase(nuevaFase);
    if (typeof window !== "undefined") {
      window.scrollTo({ top: 0, behavior: "smooth" });
    }
  };

  // Paso 5 -> Paso 6 (o Flujo alternativo 6.A si el puesto no posee evaluaciones)
  const handleAvanzarDesdePuesto = async (puesto: PuestoOrdenMeritoDTO) => {
    setCargandoEvaluaciones(true);
    try {
      const lista = await obtenerEvaluacionesPuesto(puesto.codigo);
      if (lista.length === 0) {
        emitirAlertaSonoraSuave();
        setModalFeedback({
          variant: "info",
          title: "Sin evaluaciones registradas",
          message: `El puesto "${puesto.nombre}" en ${puesto.empresa} no posee evaluaciones por el momento.`,
        });
        return;
      }
      setPuestoSeleccionado(puesto);
      setEvaluacionesPuesto(lista);
      setEvaluacionesSeleccionadasIds(lista.map((ev) => ev.codigo));
      irAFase(2);
    } catch (err) {
      setModalFeedback({
        variant: "error",
        title: "No se pudieron consultar las evaluaciones",
        message:
          err instanceof Error
            ? err.message
            : "Ocurrió un error al consultar las evaluaciones del puesto.",
      });
    } finally {
      setCargandoEvaluaciones(false);
    }
  };

  // Paso 6 -> Paso 7: calcular orden de mérito
  const handleCalcularOrden = async () => {
    if (!puestoSeleccionado || evaluacionesSeleccionadasIds.length === 0) {
      return;
    }
    setCalculandoOrden(true);
    try {
      const resultado = await calcularOrdenMerito(
        puestoSeleccionado.codigo,
        evaluacionesSeleccionadasIds,
      );
      setOrdenMerito(resultado);
      irAFase(3);
    } catch (err) {
      setModalFeedback({
        variant: "error",
        title: "No se pudo emitir el orden de mérito",
        message:
          err instanceof Error
            ? err.message
            : "Ocurrió un error al calcular el orden de mérito.",
      });
    } finally {
      setCalculandoOrden(false);
    }
  };

  const handleHeaderBack = () => {
    if (fase === 3) {
      irAFase(2);
      return;
    }
    if (fase === 2) {
      irAFase(1);
      return;
    }
    router.push("/consultor");
  };

  const reiniciarNuevaConsulta = () => {
    setOrdenMerito(null);
    setEvaluacionesPuesto([]);
    setEvaluacionesSeleccionadasIds([]);
    setPuestoSeleccionado(null);
    irAFase(1);
  };

  return (
    <div className="min-h-screen flex flex-col bg-orden-merito-surface">
      <Navbar
        activeSection="evaluaciones"
        onNavigate={(href) => router.push(href)}
      />

      <main className="mx-auto w-full max-w-[1440px] flex-1 px-3 sm:px-4 min-[1280px]:px-6 2xl:px-8 py-5 sm:py-6">
        <PageHeader
          title="Orden de mérito"
          subtitle={SUBTITULOS_POR_FASE[fase]}
          onBack={handleHeaderBack}
          rightSlot={<Stepper steps={STEPS_CU28} currentStep={fase} />}
        />

        <div key={`om-fase-${fase}`} className={stepAnimClass}>
          {fase === 1 && (
            <PantallaBusquedaPuestoOrdenMerito
              criterios={criterios}
              onCriteriosChange={setCriterios}
              puestos={puestos}
              busquedaEjecutada={busquedaEjecutada}
              estadosAplicados={estadosAplicados}
              onBusquedaCompletada={(lista, estados) => {
                setPuestos(lista);
                setEstadosAplicados(estados);
                setBusquedaEjecutada(true);
              }}
              onLimpiarResultados={() => {
                setPuestos([]);
                setEstadosAplicados([]);
                setBusquedaEjecutada(false);
                setPuestoSeleccionado(null);
              }}
              puestoSeleccionado={puestoSeleccionado}
              onSeleccionarPuesto={setPuestoSeleccionado}
              cargandoSiguiente={cargandoEvaluaciones}
              onEmitirOrdenMerito={(p) => void handleAvanzarDesdePuesto(p)}
              onCancelar={() => router.push("/consultor")}
            />
          )}

          {fase === 2 && puestoSeleccionado && (
            <PantallaSeleccionEvaluacionesOrdenMerito
              puesto={puestoSeleccionado}
              evaluaciones={evaluacionesPuesto}
              seleccionadasIds={evaluacionesSeleccionadasIds}
              onSeleccionadasChange={setEvaluacionesSeleccionadasIds}
              calculando={calculandoOrden}
              onAtras={() => irAFase(1)}
              onCancelar={() => router.push("/consultor")}
              onConfirmar={() => void handleCalcularOrden()}
            />
          )}

          {fase === 3 && puestoSeleccionado && ordenMerito && (
            <PantallaVisualizacionOrdenMerito
              puestoId={puestoSeleccionado.codigo}
              evaluacionesIds={evaluacionesSeleccionadasIds}
              ordenMerito={ordenMerito}
              onCambiarEvaluaciones={() => irAFase(2)}
              onNuevaConsulta={reiniciarNuevaConsulta}
              onFinalizar={() => router.push("/consultor")}
            />
          )}
        </div>
      </main>

      <FeedbackModal
        open={Boolean(modalFeedback)}
        variant={modalFeedback?.variant ?? "info"}
        title={modalFeedback?.title ?? ""}
        message={modalFeedback?.message ?? ""}
        onClose={() => setModalFeedback(null)}
      />
    </div>
  );
}
