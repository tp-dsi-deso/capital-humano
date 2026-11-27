"use client";

import React, { Suspense, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import {
  AlertCircleIcon,
  BriefcaseIcon,
  Button,
  Card,
  ClearXIcon,
  ClipboardCheckIcon,
  InfoBubbleIcon,
  LogoCapitalHumano,
} from "@/components/ui";

function SelectorPerfilContenido() {
  const router = useRouter();
  const searchParams = useSearchParams();
  const sesionCerrada = searchParams.get("sesionCerrada");
  const [avisoDescartado, setAvisoDescartado] = useState(false);

  const mostrarAvisoSesionCerrada = Boolean(sesionCerrada) && !avisoDescartado;

  const cerrarAviso = () => {
    setAvisoDescartado(true);
    router.replace("/", { scroll: false });
  };

  return (
    <div className="min-h-screen flex flex-col justify-center bg-cuestionario-neutral px-4 sm:px-6 py-10">
      <main className="mx-auto w-full max-w-[920px] flex flex-col gap-6 animate-view-enter">
        {/* Encabezado de marca neutro (sin navbar) */}
        <div className="flex flex-col items-center text-center gap-2.5">
          <div className="flex items-center gap-3">
            <LogoCapitalHumano size={42} />
            <span className="text-[28px] sm:text-[32px] font-bold tracking-tight text-[var(--brand-primario-fuerte)]">
              Capital Humano
            </span>
          </div>
          <p className="text-[15px] sm:text-[16px] text-[var(--texto-secundario)] max-w-[600px]">
            Sistema de Gestión de Evaluaciones de Perfiles — Seleccione el
            perfil con el que desea ingresar.
          </p>
        </div>

        {/* Cartel cuando se cerró sesión desde Consultor o Candidato */}
        {mostrarAvisoSesionCerrada && (
          <div
            role="status"
            className="rounded-[8px] border border-[var(--brand-primario-fuerte)]/40 bg-white px-4 py-3.5 shadow-[0_2px_8px_rgba(37,46,78,0.08)] flex items-start justify-between gap-3"
          >
            <div className="flex items-start gap-3">
              <InfoBubbleIcon
                size={20}
                className="text-[var(--brand-primario-fuerte)] shrink-0 mt-0.5"
              />
              <div className="text-[14px] text-[var(--texto-primario)] leading-relaxed">
                <p className="font-semibold text-[var(--brand-primario-fuerte)]">
                  Sesión finalizada{" "}
                  {sesionCerrada === "candidato"
                    ? "(Candidato)"
                    : sesionCerrada === "consultor"
                      ? "(Consultor)"
                      : ""}
                </p>
                <p className="text-[var(--texto-secundario)]">
                  La pantalla de inicio de sesión aún no fue implementada, por
                  lo que se redirigió nuevamente a este selector de perfiles.
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={cerrarAviso}
              aria-label="Cerrar aviso"
              className="p-1 text-[var(--texto-secundario)] hover:text-[var(--texto-primario)] cursor-pointer shrink-0"
            >
              <ClearXIcon size={12} />
            </button>
          </div>
        )}

        {/* Aviso informativo de autenticación pendiente */}
        <div className="rounded-[8px] border border-[var(--borde-advertencia)] bg-[var(--superficie-advertencia-sutil)] px-4 py-3 flex items-start gap-3">
          <AlertCircleIcon
            size={20}
            className="text-[var(--estado-advertencia-fuerte)] shrink-0 mt-0.5"
          />
          <p className="text-[13.5px] sm:text-[14px] leading-relaxed text-[var(--estado-advertencia-fuerte)]">
            <strong>Acceso temporal sin login:</strong> el módulo de
            autenticación todavía no se encuentra implementado. Al elegir una
            opción se asume que el usuario ya inició sesión con ese perfil.
          </p>
        </div>

        {/* Alternativas de ingreso */}
        <div className="grid grid-cols-1 md:grid-cols-2 gap-5">
          <Card className="bg-white p-6 flex flex-col justify-between gap-6">
            <div className="space-y-3">
              <div className="inline-flex h-11 w-11 items-center justify-center rounded-[8px] bg-[#ECEEF3] text-[var(--brand-primario-fuerte)]">
                <BriefcaseIcon size={22} />
              </div>
              <div className="space-y-1.5">
                <h1 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
                  Entrar como Consultor
                </h1>
                <p className="cuerpo-pequeno text-[var(--texto-secundario)] leading-relaxed">
                  Acceda al panel interno de RRHH para administrar el banco de
                  preguntas y generar evaluaciones con claves de ingreso para
                  candidatos.
                </p>
              </div>
            </div>

            <div className="flex justify-end pt-2 border-t border-[#E4E5EA]">
              <Button
                variant="primary"
                onClick={() => router.push("/consultor")}
                className="w-full sm:w-auto"
              >
                Ingresar como Consultor
              </Button>
            </div>
          </Card>

          <Card className="bg-white p-6 flex flex-col justify-between gap-6">
            <div className="space-y-3">
              <div className="inline-flex h-11 w-11 items-center justify-center rounded-[8px] bg-[var(--superficie-exito-sutil)] text-[var(--estado-exito-fuerte)]">
                <ClipboardCheckIcon size={22} />
              </div>
              <div className="space-y-1.5">
                <h2 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
                  Entrar como Candidato
                </h2>
                <p className="cuerpo-pequeno text-[var(--texto-secundario)] leading-relaxed">
                  Acceda al portal de evaluación del postulante para consultar
                  las pautas, iniciar o retomar un cuestionario asignado por
                  bloques.
                </p>
              </div>
            </div>

            <div className="flex justify-end pt-2 border-t border-[#E4E5EA]">
              <Button
                variant="success"
                onClick={() => router.push("/cuestionario")}
                className="w-full sm:w-auto"
              >
                Ingresar como Candidato
              </Button>
            </div>
          </Card>
        </div>
      </main>
    </div>
  );
}

export default function HomePage() {
  return (
    <Suspense
      fallback={
        <div className="min-h-screen bg-cuestionario-neutral flex items-center justify-center text-[15px] text-[var(--texto-secundario)]">
          Cargando selector de perfiles...
        </div>
      }
    >
      <SelectorPerfilContenido />
    </Suspense>
  );
}
