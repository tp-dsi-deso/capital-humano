"use client";

import React from "react";
import type { SortDirection } from "@/types/common";
import { SortArrowsIcon } from "./Icons";

export interface SortHeaderProps {
  /** Texto visible de la columna. */
  label: string;
  /** Indica si esta columna es la que ordena actualmente la tabla. */
  active: boolean;
  /** Dirección actual de ordenamiento ("asc" o "desc"). */
  direction: SortDirection;
  /** Acción a ejecutar al hacer clic para ordenar o invertir dirección. */
  onClick: () => void;
  /** Clases opcionales para ajustar tamaño en tablas compactas. */
  className?: string;
}

/**
 * Botón de encabezado ordenable reutilizable para tablas y grillas.
 */
export function SortHeader({
  label,
  active,
  direction,
  onClick,
  className = "",
}: SortHeaderProps) {
  return (
    <button
      type="button"
      onClick={onClick}
      className={`inline-flex items-center gap-1.5 font-medium text-[15px] text-[var(--texto-primario)] hover:text-[var(--brand-primario-fuerte)] cursor-pointer select-none whitespace-nowrap ${className}`}
    >
      <span>{label}</span>
      <SortArrowsIcon
        size={15}
        className={
          active
            ? "text-[var(--brand-primario-fuerte)]"
            : "text-[var(--texto-primario)]/70"
        }
      />
      {active && (
        <span className="text-[10px] text-[var(--brand-primario-fuerte)]">
          {direction === "asc" ? "▲" : "▼"}
        </span>
      )}
    </button>
  );
}
