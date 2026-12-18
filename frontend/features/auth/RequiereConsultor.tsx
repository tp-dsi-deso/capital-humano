"use client";

import React, { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { LoadingState } from "@/components/ui";
import {
  extraerSesionCandidato,
  extraerSesionConsultor,
  guardarSesionConsultor,
  limpiarSesionConsultor,
  obtenerSesionConsultor,
} from "@/lib/authSession";
import { obtenerSesionActual } from "@/services/authService";
import { ErrorVerificacionSesion } from "./ErrorVerificacionSesion";

export interface RequiereConsultorProps {
  children: React.ReactNode;
}

/**
 * Guard de rutas para consultores. Valida la sesión real contra `GET /auth/me`
 * antes de montar la pantalla protegida y sincroniza `localStorage`.
 */
export function RequiereConsultor({ children }: RequiereConsultorProps) {
  const router = useRouter();
  const [verificado, setVerificado] = useState(false);
  const [errorRed, setErrorRed] = useState<string | null>(null);
  const [intento, setIntento] = useState(0);

  const reintentar = useCallback(() => {
    setErrorRed(null);
    setIntento((n) => n + 1);
  }, []);

  useEffect(() => {
    let cancelado = false;
    const teniaSesionPrevia = Boolean(obtenerSesionConsultor());

    const verificar = async () => {
      try {
        const dto = await obtenerSesionActual();
        if (cancelado) return;

        const sesionConsultor = dto ? extraerSesionConsultor(dto) : null;
        if (sesionConsultor) {
          guardarSesionConsultor(sesionConsultor);
          setVerificado(true);
          return;
        }

        limpiarSesionConsultor();
        const sesionCandidato = dto ? extraerSesionCandidato(dto) : null;
        if (sesionCandidato) {
          router.replace(`/cuestionario/${sesionCandidato.cuestionarioId}`);
          return;
        }
        router.replace(teniaSesionPrevia ? "/?sesionCerrada=expirada" : "/");
      } catch (err) {
        if (cancelado) return;
        setErrorRed(
          err instanceof Error
            ? err.message
            : "No se pudo conectar con el servidor para validar su sesión."
        );
      }
    };

    void verificar();
    return () => {
      cancelado = true;
    };
  }, [router, intento]);

  if (errorRed) {
    return (
      <ErrorVerificacionSesion
        mensaje={errorRed}
        className="bg-capital-grid"
        onReintentar={reintentar}
        onVolverInicio={() => router.replace("/")}
      />
    );
  }

  if (!verificado) {
    return (
      <LoadingState
        title="Verificando sesión..."
        className="min-h-screen bg-[var(--superficie-primaria)]"
      />
    );
  }

  return <>{children}</>;
}
