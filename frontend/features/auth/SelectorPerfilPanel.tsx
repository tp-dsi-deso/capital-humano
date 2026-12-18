"use client";

import React from "react";
import { ArrowBackIcon } from "@/components/ui";

export interface SelectorPerfilPanelProps {
  titulo: string;
  subtitulo: string;
  textoBoton: string;
  variante: "claro" | "oscuro";
  esEncabezadoPrincipal?: boolean;
  onSeleccionar: () => void;
}

/**
 * Bloque central de cada mitad en la pantalla dividida de selección de perfil.
 */
export function SelectorPerfilPanel({
  titulo,
  subtitulo,
  textoBoton,
  variante,
  esEncabezadoPrincipal = false,
  onSeleccionar,
}: SelectorPerfilPanelProps) {
  const esClaro = variante === "claro";
  const claseTitulo = `text-[44px] font-bold leading-none tracking-tight sm:text-[56px] ${
    esClaro
      ? "text-[var(--brand-primario-fuerte)]"
      : "text-[var(--superficie-primaria)]"
  }`;

  return (
    <div className="animate-login-popup flex flex-col items-center text-center">
      {esEncabezadoPrincipal ? (
        <h1 className={claseTitulo}>{titulo}</h1>
      ) : (
        <h2 className={claseTitulo}>{titulo}</h2>
      )}
      <p
        className={`mt-3 text-[15px] sm:text-[16px] ${
          esClaro
            ? "text-[var(--texto-primario)]"
            : "text-[var(--superficie-primaria)]/90"
        }`}
      >
        {subtitulo}
      </p>
      <button
        type="button"
        onClick={onSeleccionar}
        className={`mt-6 inline-flex cursor-pointer items-center gap-2.5 rounded-[10px] border-2 px-7 py-2.5 text-[15px] font-semibold transition-colors ${
          esClaro
            ? "ch-shadow-btn border-[var(--brand-primario-fuerte)] bg-[var(--superficie-primaria)] text-[var(--brand-primario-fuerte)] hover:bg-[var(--superficie-marca-sutil)] active:bg-[var(--superficie-sutil)]"
            : "border-[var(--superficie-primaria)] bg-[var(--brand-primario-fuerte)] text-[var(--superficie-primaria)] hover:bg-[var(--brand-primario-hover)] active:bg-[var(--brand-primario-activo)]"
        }`}
      >
        <span>{textoBoton}</span>
        <ArrowBackIcon size={14} className="rotate-180" />
      </button>
    </div>
  );
}
