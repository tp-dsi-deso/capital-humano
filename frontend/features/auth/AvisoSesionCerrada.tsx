"use client";

import React from "react";
import { ClearXIcon, InfoBubbleIcon } from "@/components/ui";

export interface AvisoSesionCerradaProps {
  motivo: string;
  onCerrar: () => void;
}

/**
 * Aviso descartable que se muestra al volver al login tras cerrar sesión o expirar.
 */
export function AvisoSesionCerrada({
  motivo,
  onCerrar,
}: AvisoSesionCerradaProps) {
  const esExpirada = motivo === "expirada";
  const sufijo =
    motivo === "candidato"
      ? " (Candidato)"
      : motivo === "consultor"
        ? " (Consultor)"
        : "";
  const titulo = esExpirada ? "Sesión expirada" : `Sesión finalizada${sufijo}`;
  const descripcion = esExpirada
    ? "Inicie sesión nuevamente para continuar."
    : "Su sesión se cerró correctamente.";

  return (
    <div
      role="status"
      className="animate-view-enter fixed left-1/2 top-5 z-40 flex w-[calc(100%-2rem)] max-w-[440px] -translate-x-1/2 items-start justify-between gap-3 rounded-[8px] border border-[var(--brand-primario-medio)] bg-[var(--superficie-primaria)] px-4 py-3 shadow-[var(--sombra-tarjeta)]"
    >
      <div className="flex items-start gap-2.5">
        <InfoBubbleIcon
          size={19}
          className="mt-0.5 shrink-0 text-[var(--brand-primario-fuerte)]"
        />
        <div className="text-[13.5px] leading-snug">
          <p className="font-semibold text-[var(--brand-primario-fuerte)]">
            {titulo}
          </p>
          <p className="text-[var(--texto-secundario)]">{descripcion}</p>
        </div>
      </div>
      <button
        type="button"
        onClick={onCerrar}
        aria-label="Cerrar aviso"
        className="shrink-0 cursor-pointer rounded-[4px] p-1 text-[var(--texto-secundario)] transition-colors hover:bg-[var(--superficie-sutil)] hover:text-[var(--texto-primario)]"
      >
        <ClearXIcon size={11} />
      </button>
    </div>
  );
}
