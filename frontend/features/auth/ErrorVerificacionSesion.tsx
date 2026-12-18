"use client";

import React from "react";
import { AlertCircleIcon, Button } from "@/components/ui";

export interface ErrorVerificacionSesionProps {
  mensaje: string;
  className?: string;
  onReintentar: () => void;
  onVolverInicio: () => void;
}

/**
 * Tarjeta de error mostrada por los guards de ruta cuando falla la conexión con
 * el servidor al verificar `GET /auth/me` (distinto de `401` por sesión expirada).
 */
export function ErrorVerificacionSesion({
  mensaje,
  className = "bg-[var(--superficie-primaria)]",
  onReintentar,
  onVolverInicio,
}: ErrorVerificacionSesionProps) {
  return (
    <main
      className={`flex min-h-screen w-full items-center justify-center px-4 py-8 ${className}`}
    >
      <div className="flex w-full max-w-[480px] flex-col gap-4 rounded-[8px] border-2 border-[var(--estado-error-fuerte)] bg-[var(--superficie-primaria)] p-7 shadow-[var(--sombra-tarjeta)]">
        <div className="flex items-center gap-3 text-[var(--estado-error-fuerte)]">
          <AlertCircleIcon size={24} className="shrink-0" />
          <h1 className="text-[20px] font-bold text-[var(--texto-primario)]">
            No se pudo verificar la sesión
          </h1>
        </div>
        <p className="rounded-[6px] bg-[var(--superficie-secundaria)] px-4 py-3 text-[14.5px] text-[var(--texto-primario)]">
          {mensaje}
        </p>
        <div className="flex flex-wrap justify-end gap-3">
          <Button variant="secondary" onClick={onVolverInicio}>
            Volver al inicio
          </Button>
          <Button variant="primary" onClick={onReintentar}>
            Reintentar
          </Button>
        </div>
      </div>
    </main>
  );
}
