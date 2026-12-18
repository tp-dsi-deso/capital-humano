"use client";

import React, { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import {
  Navbar,
  PageHeader,
  Stepper,
  UnsavedChangesModal,
  type StepItem,
} from "@/components/ui";
import type {
  CandidatoBusquedaDTO,
  CriteriosBusquedaCandidato,
  PuestoDetalleDTO,
} from "@/types/evaluacion";
import { PantallaSeleccionCandidatosEvaluacion } from "./PantallaSeleccionCandidatosEvaluacion";
import { PantallaSeleccionPuestoEvaluacion } from "./PantallaSeleccionPuestoEvaluacion";
import { PantallaConfirmacionEvaluacion } from "./PantallaConfirmacionEvaluacion";

type FaseCU25 = 1 | 2 | 3;

const STEPS_CU25: StepItem[] = [
  { number: 1, label: "Selección" },
  { number: 2, label: "Evaluación" },
  { number: 3, label: "Confirmación" },
];

const SUBTITULOS_POR_FASE: Record<FaseCU25, string> = {
  1: "Busque y seleccione los candidatos que participarán del proceso de evaluación.",
  2: "Seleccione el puesto para el cual se evaluarán los candidatos seleccionados.",
  3: "Revise el resumen de la evaluación antes de generar los cuestionarios.",
};

const CRITERIOS_INICIALES: CriteriosBusquedaCandidato = {
  nombre: "",
  apellido: "",
  nroCandidato: "",
  estados: [],
};

export function EvaluarCandidatosWizard() {
  const router = useRouter();

  const [sessionKey, setSessionKey] = useState(0);
  const [fase, setFase] = useState<FaseCU25>(1);
  const [stepAnimClass, setStepAnimClass] =
    useState<string>("animate-view-enter");

  // Estado del flujo actual (se reinicia por completo al salir o finalizar)
  const [criterios, setCriterios] =
    useState<CriteriosBusquedaCandidato>(CRITERIOS_INICIALES);
  const [resultadosBusqueda, setResultadosBusqueda] = useState<
    CandidatoBusquedaDTO[]
  >([]);
  const [busquedaEjecutada, setBusquedaEjecutada] = useState(false);
  const [candidatosAEvaluar, setCandidatosAEvaluar] = useState<
    CandidatoBusquedaDTO[]
  >([]);

  // Estado Fase 2
  const [selectedEmpresaCodigo, setSelectedEmpresaCodigo] = useState("");
  const [selectedPuestoNombre, setSelectedPuestoNombre] = useState("");
  const [detallePuesto, setDetallePuesto] = useState<PuestoDetalleDTO | null>(
    null
  );

  // Guardián de navegación / Modal de confirmación de cancelación (12.A)
  const [pendingNavHref, setPendingNavHref] = useState<string | null>(null);
  const [mostrarModalCancelar, setMostrarModalCancelar] = useState(false);

  const reiniciarFlujo = useCallback(() => {
    setFase(1);
    setStepAnimClass("animate-view-enter");
    setCriterios({ ...CRITERIOS_INICIALES, estados: [] });
    setResultadosBusqueda([]);
    setBusquedaEjecutada(false);
    setCandidatosAEvaluar([]);
    setSelectedEmpresaCodigo("");
    setSelectedPuestoNombre("");
    setDetallePuesto(null);
    setSessionKey((k) => k + 1);
  }, []);

  const irAFase = (nuevaFase: FaseCU25) => {
    setStepAnimClass(
      nuevaFase > fase ? "animate-step-forward" : "animate-step-backward"
    );
    setFase(nuevaFase);
  };

  const hayProgresoSinGuardar =
    fase > 1 || candidatosAEvaluar.length > 0 || detallePuesto !== null;

  // Guardián de salida del navegador (recarga / cierre de pestaña)
  useEffect(() => {
    if (!hayProgresoSinGuardar) return;
    const handleBeforeUnload = (e: BeforeUnloadEvent) => {
      e.preventDefault();
      e.returnValue = "";
    };
    window.addEventListener("beforeunload", handleBeforeUnload);
    return () => window.removeEventListener("beforeunload", handleBeforeUnload);
  }, [hayProgresoSinGuardar]);

  // Si el navegador restaura la página desde bfcache (botón Atrás/Adelante), reinicia desde cero
  useEffect(() => {
    const handlePageShow = (e: PageTransitionEvent) => {
      if (e.persisted) {
        reiniciarFlujo();
      }
    };
    window.addEventListener("pageshow", handlePageShow);
    return () => window.removeEventListener("pageshow", handlePageShow);
  }, [reiniciarFlujo]);

  const solicitarSalida = (destinoHref: string = "/consultor") => {
    if (hayProgresoSinGuardar) {
      setPendingNavHref(destinoHref);
      setMostrarModalCancelar(true);
    } else {
      reiniciarFlujo();
      router.push(destinoHref);
    }
  };

  const handleNavbarNavigate = (href: string) => {
    if (href === "/evaluar-candidatos") {
      if (hayProgresoSinGuardar) {
        setPendingNavHref("/evaluar-candidatos");
        setMostrarModalCancelar(true);
      } else {
        reiniciarFlujo();
      }
      return;
    }
    solicitarSalida(href);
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
    solicitarSalida("/consultor");
  };

  const confirmarCancelar = () => {
    const destino = pendingNavHref || "/consultor";
    setMostrarModalCancelar(false);
    setPendingNavHref(null);
    reiniciarFlujo();

    if (destino === "/evaluar-candidatos") {
      return;
    }

    router.push(destino);
  };

  const cerrarModalConfirmacion = () => {
    setMostrarModalCancelar(false);
    setPendingNavHref(null);
  };

  const handleEvaluacionFinalizada = () => {
    reiniciarFlujo();
    router.push("/consultor");
  };

  return (
    <div className="min-h-screen flex flex-col">
      <Navbar
        activeSection="evaluaciones"
        onNavigate={handleNavbarNavigate}
      />

      <main className="mx-auto w-full max-w-[1440px] flex-1 px-3 sm:px-4 min-[1280px]:px-6 2xl:px-8 py-5 sm:py-6">
        <PageHeader
          title="Evaluar candidatos"
          subtitle={SUBTITULOS_POR_FASE[fase]}
          onBack={handleHeaderBack}
          rightSlot={<Stepper steps={STEPS_CU25} currentStep={fase} />}
        />

        <div key={`${sessionKey}-${fase}`} className={stepAnimClass}>
          {fase === 1 && (
            <PantallaSeleccionCandidatosEvaluacion
              criterios={criterios}
              onCriteriosChange={setCriterios}
              resultadosBusqueda={resultadosBusqueda}
              busquedaEjecutada={busquedaEjecutada}
              onResultadosChange={(res, ejecutada) => {
                setResultadosBusqueda(res);
                setBusquedaEjecutada(ejecutada);
              }}
              candidatosAEvaluar={candidatosAEvaluar}
              onCandidatosAEvaluarChange={setCandidatosAEvaluar}
              onSiguiente={() => irAFase(2)}
            />
          )}

          {fase === 2 && (
            <PantallaSeleccionPuestoEvaluacion
              candidatosAEvaluar={candidatosAEvaluar}
              selectedEmpresaCodigo={selectedEmpresaCodigo}
              selectedPuestoNombre={selectedPuestoNombre}
              detallePuesto={detallePuesto}
              onSelectionStateChange={({
                selectedEmpresaCodigo: emp,
                selectedPuestoNombre: pue,
                detallePuesto: det,
              }) => {
                setSelectedEmpresaCodigo(emp);
                setSelectedPuestoNombre(pue);
                setDetallePuesto(det);
              }}
              onAtras={() => irAFase(1)}
              onSiguiente={() => irAFase(3)}
            />
          )}

          {fase === 3 && detallePuesto && (
            <PantallaConfirmacionEvaluacion
              candidatosAEvaluar={candidatosAEvaluar}
              detallePuesto={detallePuesto}
              onAtras={() => irAFase(2)}
              onSolicitarCancelar={() => solicitarSalida("/consultor")}
              onEvaluacionFinalizada={handleEvaluacionFinalizada}
            />
          )}
        </div>
      </main>

      <UnsavedChangesModal
        open={mostrarModalCancelar}
        onStay={cerrarModalConfirmacion}
        onDiscard={confirmarCancelar}
      />
    </div>
  );
}
