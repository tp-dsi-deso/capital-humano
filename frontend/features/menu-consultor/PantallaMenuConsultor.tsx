"use client";

import React, { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { FuncionalidadPendienteModal, Navbar } from "@/components/ui";
import {
  formatearNombreUsuario,
  obtenerSesionConsultor,
} from "@/lib/authSession";
import { obtenerUltimaEvaluacionConsultor } from "@/services/evaluacionService";
import type { UltimaEvaluacionConsultorResponseDTO } from "@/types/evaluacion";
import { SectorBienvenidaUltimaEvaluacion } from "./SectorBienvenidaUltimaEvaluacion";
import { SectorEstadoFactores } from "./SectorEstadoFactores";
import { SectorGestionCarousel } from "./SectorGestionCarousel";
import { SectorTipRedaccion } from "./SectorTipRedaccion";

/**
 * Pantalla principal del consultor. Integra el saludo contextual, el resumen
 * animado de la última evaluación creada, los accesos rápidos de gestión,
 * las recomendaciones de redacción y el espacio para el estado de factores.
 */
export function PantallaMenuConsultor() {
  const router = useRouter();

  const [ultimaEvaluacion, setUltimaEvaluacion] =
    useState<UltimaEvaluacionConsultorResponseDTO | null>(null);
  const [cargandoEvaluacion, setCargandoEvaluacion] = useState(true);
  const [errorEvaluacion, setErrorEvaluacion] = useState<string | null>(null);
  const [funcionalidadPendiente, setFuncionalidadPendiente] = useState<
    string | null
  >(null);

  const cargarUltimaEvaluacion = useCallback(async () => {
    setCargandoEvaluacion(true);
    setErrorEvaluacion(null);
    try {
      const datos = await obtenerUltimaEvaluacionConsultor();
      setUltimaEvaluacion(datos);
    } catch (err) {
      setErrorEvaluacion(
        err instanceof Error
          ? err.message
          : "No se pudo consultar la última evaluación creada.",
      );
    } finally {
      setCargandoEvaluacion(false);
    }
  }, []);

  useEffect(() => {
    void cargarUltimaEvaluacion();
  }, [cargarUltimaEvaluacion]);

  const handleVerOrdenMerito = (puestoId: number, evaluacionId: number) => {
    router.push(
      `/orden-merito?puestoId=${puestoId}&evaluacionId=${evaluacionId}`,
    );
  };

  const sesion = obtenerSesionConsultor();
  const nombreConsultor = sesion
    ? formatearNombreUsuario(sesion.nombreCompleto)
    : "Consultor";

  return (
    <div className="min-h-screen flex flex-col bg-[var(--superficie-secundaria)]">
      <Navbar
        activeSection="inicio"
        onNavigate={(href) => router.push(href)}
      />

      <main className="mx-auto w-full max-w-[1280px] flex-1 px-4 sm:px-6 lg:px-8 py-8 sm:py-10 flex flex-col gap-9 animate-view-enter">
        <SectorBienvenidaUltimaEvaluacion
          consultorNombre={nombreConsultor}
          ultimaEvaluacion={ultimaEvaluacion}
          cargando={cargandoEvaluacion}
          error={errorEvaluacion}
          onReintentar={() => void cargarUltimaEvaluacion()}
          onVerOrdenMerito={handleVerOrdenMerito}
        />

        <SectorGestionCarousel
          onNavigate={(href) => router.push(href)}
          onFuncionalidadPendiente={setFuncionalidadPendiente}
        />

        <SectorTipRedaccion />

        <SectorEstadoFactores />
      </main>

      <FuncionalidadPendienteModal
        open={Boolean(funcionalidadPendiente)}
        funcionalidad={funcionalidadPendiente}
        onClose={() => setFuncionalidadPendiente(null)}
      />
    </div>
  );
}
