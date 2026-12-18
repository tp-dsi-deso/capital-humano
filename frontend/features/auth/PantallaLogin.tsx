"use client";

import React, { useEffect, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import { ArrowBackIcon, LogoCapitalHumano } from "@/components/ui";
import { ApiNegocioError } from "@/lib/apiClient";
import {
  extraerSesionCandidato,
  extraerSesionConsultor,
  guardarSesionCandidato,
  guardarSesionConsultor,
} from "@/lib/authSession";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import { loginCandidato, loginConsultor } from "@/services/authService";
import type { LoginCandidatoRequestDTO, LoginConsultorRequestDTO } from "@/types/auth";
import { AvisoSesionCerrada } from "./AvisoSesionCerrada";
import { BannerErrorLogin } from "./BannerErrorLogin";
import { FondoGeometricoLogin, type VistaLogin } from "./FondoGeometricoLogin";
import { FormularioLoginCandidato } from "./FormularioLoginCandidato";
import { FormularioLoginConsultor } from "./FormularioLoginConsultor";
import { PantallaBienvenidaLogin } from "./PantallaBienvenidaLogin";
import { SelectorPerfilPanel } from "./SelectorPerfilPanel";

const DURACION_BIENVENIDA_MS = 3900;

interface ErrorBanner {
  id: number;
  mensaje: string;
}

const ANCHO_PANEL_IZQ: Record<VistaLogin, string> = {
  bienvenida: "w-full min-h-screen md:flex-none md:w-full",
  selector: "w-full flex-1 md:flex-none md:w-1/2",
  candidato: "w-full flex-1 md:flex-none md:w-[80%]",
  consultor: "w-full md:flex-none md:w-[20%]",
};

const ANCHO_PANEL_DER: Record<VistaLogin, string> = {
  bienvenida: "w-0 h-0 opacity-0 pointer-events-none md:flex-none md:w-0 md:h-auto",
  selector: "w-full flex-1 opacity-100 md:flex-none md:w-1/2",
  candidato: "w-full opacity-100 md:flex-none md:w-[20%]",
  consultor: "w-full flex-1 opacity-100 md:flex-none md:w-[80%]",
};

/**
 * Orquestador principal de la pantalla de inicio de sesión (CU 01):
 * coordina la bienvenida animada, el selector dividido de perfiles y las
 * transiciones de expansión hacia los formularios de consultor y candidato.
 */
export function PantallaLogin() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const sesionCerrada = searchParams.get("sesionCerrada");

  const [inicioConBienvenida] = useState(() => !sesionCerrada);
  const [vista, setVista] = useState<VistaLogin>(() => (sesionCerrada ? "selector" : "bienvenida"));
  const [avisoDescartado, setAvisoDescartado] = useState(false);
  const [cargando, setCargando] = useState(false);
  const [error, setError] = useState<ErrorBanner | null>(null);

  useEffect(() => {
    if (vista !== "bienvenida") return;
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      const raf = window.requestAnimationFrame(() => setVista("selector"));
      return () => window.cancelAnimationFrame(raf);
    }
    const timer = window.setTimeout(() => setVista("selector"), DURACION_BIENVENIDA_MS);
    return () => window.clearTimeout(timer);
  }, [vista]);

  const cambiarVista = (nueva: VistaLogin) => {
    setError(null);
    setVista(nueva);
  };

  const registrarError = (err: unknown) => {
    const mensaje =
      err instanceof ApiNegocioError || err instanceof Error
        ? err.message
        : "Ocurrió un error al iniciar sesión. Intente nuevamente.";
    setError({ id: Date.now(), mensaje });
    emitirAlertaSonoraSuave();
  };

  const manejarLoginConsultor = async (credenciales: LoginConsultorRequestDTO) => {
    setCargando(true);
    setError(null);
    try {
      const sesion = extraerSesionConsultor(await loginConsultor(credenciales));
      if (!sesion) throw new Error("La respuesta de autenticación no corresponde a un consultor.");
      guardarSesionConsultor(sesion);
      router.push("/consultor");
    } catch (err) {
      registrarError(err);
      setCargando(false);
    }
  };

  const manejarLoginCandidato = async (credenciales: LoginCandidatoRequestDTO) => {
    setCargando(true);
    setError(null);
    try {
      const sesion = extraerSesionCandidato(await loginCandidato(credenciales));
      if (!sesion) throw new Error("La respuesta de autenticación no corresponde a un candidato.");
      guardarSesionCandidato(sesion);
      router.push(`/cuestionario/${sesion.cuestionarioId}`);
    } catch (err) {
      registrarError(err);
      setCargando(false);
    }
  };

  const esBienvenida = vista === "bienvenida";
  const esCandidato = vista === "candidato";

  return (
    <main className="relative flex min-h-screen w-full flex-col overflow-hidden bg-[var(--superficie-primaria)] md:h-screen md:flex-row">
      <FondoGeometricoLogin vista={vista} animarEntrada={inicioConBienvenida} />

      {sesionCerrada && !avisoDescartado && (
        <AvisoSesionCerrada
          motivo={sesionCerrada}
          onCerrar={() => {
            setAvisoDescartado(true);
            router.replace("/", { scroll: false });
          }}
        />
      )}

      {esBienvenida && <PantallaBienvenidaLogin onContinuar={() => cambiarVista("selector")} />}

      <section className={`ch-login-panel-transition relative flex flex-col justify-between overflow-hidden bg-[var(--superficie-primaria)] ${ANCHO_PANEL_IZQ[vista]}`}>
        <div className={`relative z-20 flex min-w-[180px] items-center gap-2.5 px-6 pt-5 transition-opacity duration-700 ease-in-out sm:px-8 sm:pt-6 ${esBienvenida ? "opacity-0" : "opacity-100"}`}>
          <LogoCapitalHumano size={26} />
          <span className="text-[15px] font-bold tracking-tight text-[var(--brand-primario-fuerte)]">Capital Humano</span>
        </div>

        <div className="relative z-20 flex flex-1 items-center justify-center px-6 py-6 sm:px-8">
          {vista === "selector" && (
            <SelectorPerfilPanel titulo="Candidato" subtitulo="Ingrese para realizar cuestionario asignado" textoBoton="Realizar evaluación" variante="claro" esEncabezadoPrincipal onSeleccionar={() => cambiarVista("candidato")} />
          )}
          {vista === "candidato" && (
            <div className="animate-login-card-enter w-full max-w-[460px] min-w-[min(100%,300px)]">
              <FormularioLoginCandidato cargando={cargando} onLimpiarError={() => setError(null)} onEnviar={manejarLoginCandidato} />
              {error && <BannerErrorLogin key={error.id} mensaje={error.mensaje} />}
            </div>
          )}
          {vista === "consultor" && (
            <button type="button" disabled={cargando} onClick={() => cambiarVista("candidato")} className="animate-login-switch-enter flex w-full cursor-pointer flex-row items-center justify-center gap-2 text-[15px] font-medium text-[var(--brand-primario-fuerte)] transition-colors hover:text-[var(--link-fondo-claro)] disabled:cursor-not-allowed disabled:opacity-50 md:flex-col md:items-end md:gap-1.5 md:text-right">
              <span>Ingresar como<br className="hidden md:inline" /> candidato</span>
              <ArrowBackIcon size={14} />
            </button>
          )}
        </div>

        <p className={`relative z-20 hidden min-w-[200px] px-8 pb-6 text-[13px] text-[var(--texto-primario)] transition-opacity duration-700 ease-in-out md:block ${vista === "selector" ? "opacity-100" : "opacity-0"}`}>
          Capital Humano - Argentina
        </p>
      </section>

      <section className={`ch-login-panel-transition relative flex flex-col justify-between overflow-hidden bg-[var(--brand-primario-fuerte)] ${ANCHO_PANEL_DER[vista]}`}>
        <div className={`relative z-20 flex justify-end px-5 pt-5 transition-opacity duration-700 ease-in-out sm:px-8 sm:pt-6 ${esBienvenida ? "opacity-0" : "opacity-100"}`}>
          <div className="grid justify-items-end text-right text-[11px] font-medium uppercase leading-snug tracking-wider text-[var(--superficie-primaria)]/90 lg:text-[12px] xl:text-[13px]">
            <span className={`ch-login-subtitle-transition col-start-1 row-start-1 origin-top-right md:whitespace-nowrap ${esCandidato ? "opacity-100 md:opacity-0 md:scale-95" : "opacity-100 delay-150 md:scale-100"}`}>
              SISTEMA DE EVALUACIÓN DE PERFILES - TIC
            </span>
            <span aria-hidden={!esCandidato} className={`ch-login-subtitle-transition col-start-1 row-start-1 hidden origin-top-right whitespace-nowrap md:block ${esCandidato ? "scale-100 opacity-100 delay-200" : "pointer-events-none scale-105 opacity-0"}`}>
              SISTEMA DE EVALUACIÓN<br />DE PERFILES - TIC
            </span>
          </div>
        </div>

        <div className="relative z-20 flex flex-1 items-center justify-center px-6 py-6 sm:px-8">
          {vista === "selector" && (
            <SelectorPerfilPanel titulo="Consultor" subtitulo="Administre puestos, preguntas y reportes" textoBoton="Gestión y reportes" variante="oscuro" onSeleccionar={() => cambiarVista("consultor")} />
          )}
          {vista === "consultor" && (
            <div className="animate-login-card-enter w-full max-w-[460px] min-w-[min(100%,300px)]">
              <FormularioLoginConsultor cargando={cargando} onLimpiarError={() => setError(null)} onEnviar={manejarLoginConsultor} />
              {error && <BannerErrorLogin key={error.id} mensaje={error.mensaje} />}
            </div>
          )}
          {vista === "candidato" && (
            <button type="button" disabled={cargando} onClick={() => cambiarVista("consultor")} className="animate-login-switch-enter flex w-full cursor-pointer flex-row items-center justify-center gap-2 text-[15px] font-medium text-[var(--superficie-primaria)] transition-colors hover:text-[var(--link-fondo-oscuro)] disabled:cursor-not-allowed disabled:opacity-50 md:flex-col md:items-start md:gap-1.5 md:text-left">
              <span>Ingresar como<br className="hidden md:inline" /> consultor</span>
              <ArrowBackIcon size={14} className="rotate-180" />
            </button>
          )}
        </div>

        <p className={`relative z-20 hidden min-w-[200px] px-8 pb-6 text-right text-[13px] text-[var(--superficie-primaria)]/90 transition-opacity duration-700 ease-in-out md:block ${vista === "selector" ? "opacity-100" : "opacity-0"}`}>
          Seleccione su perfil para continuar
        </p>
      </section>
    </main>
  );
}
