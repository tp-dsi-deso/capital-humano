"use client";

import React, { useCallback, useEffect, useState } from "react";
import { useRouter } from "next/navigation";
import { LoadingState } from "@/components/ui";
import {
  extraerSesionCandidato,
  extraerSesionConsultor,
  guardarSesionCandidato,
  limpiarSesionCandidato,
  obtenerSesionCandidato,
} from "@/lib/authSession";
import { obtenerSesionActual } from "@/services/authService";
import { ErrorVerificacionSesion } from "./ErrorVerificacionSesion";

export interface RequiereCandidatoProps {
  cuestionarioId: number;
  children: React.ReactNode;
}

/**
 * Guard de rutas para candidatos. Valida la sesión contra `GET /auth/me` y
 * comprueba que el `cuestionarioId` de la URL coincida con el asignado al usuario.
 */
export function RequiereCandidato({
  cuestionarioId,
  children,
}: RequiereCandidatoProps) {
  const router = useRouter();
  const [cuestionarioVerificado, setCuestionarioVerificado] = useState<
    number | null
  >(null);
  const [errorRed, setErrorRed] = useState<string | null>(null);
  const [intento, setIntento] = useState(0);

  const reintentar = useCallback(() => {
    setErrorRed(null);
    setIntento((n) => n + 1);
  }, []);

  useEffect(() => {
    let cancelado = false;
    const teniaSesionPrevia = Boolean(obtenerSesionCandidato());

    const verificar = async () => {
      try {
        const dto = await obtenerSesionActual();
        if (cancelado) return;

        const sesionCandidato = dto ? extraerSesionCandidato(dto) : null;
        if (!sesionCandidato) {
          limpiarSesionCandidato();
          const sesionConsultor = dto ? extraerSesionConsultor(dto) : null;
          if (sesionConsultor) {
            router.replace("/consultor");
            return;
          }
          router.replace(teniaSesionPrevia ? "/?sesionCerrada=expirada" : "/");
          return;
        }

        guardarSesionCandidato(sesionCandidato);
        if (sesionCandidato.cuestionarioId !== cuestionarioId) {
          router.replace(`/cuestionario/${sesionCandidato.cuestionarioId}`);
          return;
        }

        setCuestionarioVerificado(sesionCandidato.cuestionarioId);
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
  }, [cuestionarioId, router, intento]);

  if (errorRed) {
    return (
      <ErrorVerificacionSesion
        mensaje={errorRed}
        className="bg-cuestionario-neutral"
        onReintentar={reintentar}
        onVolverInicio={() => router.replace("/")}
      />
    );
  }

  if (cuestionarioVerificado !== cuestionarioId) {
    return (
      <LoadingState
        title="Verificando sesión..."
        className="min-h-screen bg-cuestionario-neutral"
      />
    );
  }

  return <>{children}</>;
}
