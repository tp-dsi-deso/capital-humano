"use client";

import React, { useEffect } from "react";
import { useRouter } from "next/navigation";
import { LoadingState } from "@/components/ui";
import {
  limpiarSesionCandidato,
  limpiarSesionConsultor,
} from "@/lib/authSession";
import { cerrarSesion } from "@/services/authService";

/**
 * Pantalla intermedia de cierre de sesión del consultor.
 * Permite que los formularios intercepten `/salir` con `UnsavedChangesModal`
 * antes de invalidar la sesión HTTP en el backend.
 */
export function PantallaCierreSesion() {
  const router = useRouter();

  useEffect(() => {
    let cancelado = false;

    const salir = async () => {
      try {
        await cerrarSesion();
      } catch {
        // Aunque falle la red, limpiamos la sesión local y volvemos al login.
      } finally {
        limpiarSesionConsultor();
        limpiarSesionCandidato();
        if (!cancelado) {
          router.replace("/?sesionCerrada=consultor");
        }
      }
    };

    void salir();
    return () => {
      cancelado = true;
    };
  }, [router]);

  return (
    <LoadingState
      title="Cerrando sesión..."
      className="min-h-screen bg-[var(--superficie-primaria)]"
    />
  );
}
