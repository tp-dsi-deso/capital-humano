import React from "react";
import { SpinnerStatusIcon } from "./Icons";

export type LoadingStateVariant = "page" | "card" | "inline";

export interface LoadingStateProps {
  /** Texto principal que describe la operación en curso. */
  title?: string;
  /** Texto secundario opcional con contexto adicional. */
  subtitle?: string;
  /**
   * Presentación visual:
   * - "page": ocupa toda la pantalla y centra la tarjeta de carga.
   * - "card": muestra solo la tarjeta centrada dentro de un contenedor existente.
   * - "inline": muestra un spinner liviano sin tarjeta para modales o secciones internas.
   */
  variant?: LoadingStateVariant;
  /** Clases CSS opcionales para ajustar el contenedor (por ejemplo, el fondo en variante "page"). */
  className?: string;
}

/**
 * Indicador de carga general del sistema.
 * No declara "use client" para poder utilizarse tanto en Server Components
 * (como app/loading.tsx) como en Client Components.
 */
export function LoadingState({
  title = "Cargando...",
  subtitle,
  variant = "page",
  className = "",
}: LoadingStateProps) {
  if (variant === "inline") {
    return (
      <div
        role="status"
        aria-live="polite"
        aria-busy="true"
        className={`py-10 flex flex-col items-center justify-center gap-2.5 text-center text-[var(--texto-secundario)] ${className}`}
      >
        <SpinnerStatusIcon
          size={24}
          className="text-[var(--brand-primario-fuerte)] animate-spin"
        />
        <p className="text-[14px]">{title}</p>
        {subtitle && (
          <p className="text-[13px] text-[var(--texto-secundario)]/85">
            {subtitle}
          </p>
        )}
      </div>
    );
  }

  const card = (
    <div
      role="status"
      aria-live="polite"
      aria-busy="true"
      className={`mx-auto my-auto w-full max-w-[520px] rounded-[8px] border border-[var(--borde-tarjeta)] bg-white p-8 text-center shadow-[var(--sombra-tarjeta)] flex flex-col items-center gap-3 animate-view-enter ${
        variant === "card" ? className : ""
      }`}
    >
      <SpinnerStatusIcon
        size={28}
        className="text-[var(--brand-primario-fuerte)] animate-spin"
      />
      <p className="text-[16px] font-semibold text-[var(--brand-primario-fuerte)]">
        {title}
      </p>
      {subtitle && (
        <p className="text-[14px] text-[var(--texto-secundario)]">{subtitle}</p>
      )}
    </div>
  );

  if (variant === "card") {
    return card;
  }

  return (
    <div
      className={`min-h-screen w-full flex items-center justify-center px-4 py-8 ${className}`}
    >
      {card}
    </div>
  );
}
