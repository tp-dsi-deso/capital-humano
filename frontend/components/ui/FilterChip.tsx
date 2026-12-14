"use client";

import React from "react";
import { CheckIcon } from "./Icons";

export interface FilterChipProps {
  label: string;
  selected: boolean;
  onToggle: () => void;
  rightIcon?: React.ReactNode;
  className?: string;
}

export function FilterChip({
  label,
  selected,
  onToggle,
  rightIcon,
  className = "",
}: FilterChipProps) {
  return (
    <button
      type="button"
      onClick={onToggle}
      aria-pressed={selected}
      className={[
        "inline-flex items-center gap-2 rounded-[10px] px-3.5 py-2 text-[14px] font-medium transition-all duration-150 cursor-pointer select-none",
        selected
          ? "bg-[var(--brand-primario-fuerte)] text-white border border-[var(--brand-primario-fuerte)] shadow-sm"
          : "bg-[var(--superficie-sutil)] text-[var(--texto-secundario)] border border-[var(--borde-suave)] hover:border-[var(--brand-primario-fuerte)]/70 shadow-xs",
        className,
      ].join(" ")}
    >
      {selected && <CheckIcon size={14} className="shrink-0" />}
      <span>{label}</span>
      {rightIcon && (
        <span className="inline-flex items-center shrink-0">{rightIcon}</span>
      )}
    </button>
  );
}
