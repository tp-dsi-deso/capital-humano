"use client";

import React from "react";
import { useParams, useRouter } from "next/navigation";
import { AlertCircleIcon, Button } from "@/components/ui";
import { RequiereCandidato } from "@/features/auth/RequiereCandidato";
import { CuestionarioFlow } from "@/features/cuestionario/CuestionarioFlow";
import { NavbarCandidato } from "@/features/cuestionario/NavbarCandidato";
import { limpiarSesionCandidato } from "@/lib/authSession";
import { cerrarSesion } from "@/services/authService";

export default function CuestionarioDetallePage() {
  const params = useParams<{ id: string }>();
  const router = useRouter();

  const rawId = typeof params?.id === "string" ? params.id : "";
  const idNumerico = Number(rawId);
  const esValido = Number.isInteger(idNumerico) && idNumerico > 0;

  const handleCerrarSesion = async () => {
    limpiarSesionCandidato();
    try {
      await cerrarSesion();
    } catch {
      // Aunque falle la red, limpiamos la sesión local y volvemos al login.
    } finally {
      router.replace("/?sesionCerrada=candidato");
    }
  };

  if (!esValido) {
    return (
      <div className="min-h-screen flex flex-col bg-cuestionario-neutral">
        <NavbarCandidato
          header={null}
          onSolicitarCerrarSesion={() => void handleCerrarSesion()}
        />
        <main className="flex-1 flex items-center justify-center px-4 py-8">
          <div className="w-full max-w-[520px] rounded-[8px] border-2 border-[var(--estado-error-fuerte)] bg-white p-7 shadow-[var(--sombra-tarjeta)] flex flex-col gap-4">
            <div className="flex items-center gap-3 text-[var(--estado-error-fuerte)]">
              <AlertCircleIcon size={24} className="shrink-0" />
              <h1 className="text-[20px] font-bold text-[var(--texto-primario)]">
                Identificador de cuestionario inválido
              </h1>
            </div>
            <p className="rounded-[6px] bg-[var(--superficie-secundaria)] px-4 py-3 text-[15px] text-[var(--texto-primario)]">
              El parámetro recibido en la dirección no corresponde a un número
              de cuestionario válido.
            </p>
            <div className="flex justify-end gap-3">
              <Button variant="primary" onClick={() => router.push("/")}>
                Volver al ingreso
              </Button>
            </div>
          </div>
        </main>
      </div>
    );
  }

  return (
    <RequiereCandidato cuestionarioId={idNumerico}>
      <CuestionarioFlow cuestionarioId={idNumerico} />
    </RequiereCandidato>
  );
}
