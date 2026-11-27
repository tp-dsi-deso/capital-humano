"use client";

import React, { useLayoutEffect, useRef, useState } from "react";

export type TooltipVariant = "default" | "warning";

export interface TooltipProps {
  content: string;
  /** Permite activar/desactivar el tooltip condicionalmente (ej. solo cuando el botón está deshabilitado) */
  enabled?: boolean;
  position?: "top" | "bottom";
  /** Variante visual: "default" (azul marca) o "warning" (naranja advertencia) */
  variant?: TooltipVariant;
  children: React.ReactNode;
  className?: string;
}

const VARIANT_BG: Record<TooltipVariant, string> = {
  default: "bg-[var(--brand-primario-fuerte)]",
  warning: "bg-[var(--estado-advertencia-fuerte)]",
};

const EDGE_MARGIN_PX = 12;

/**
 * Tooltip estilizado del UI Kit Capital Humano.
 * - Solo monta el nodo del cartel mientras está visible (sin sobrecargar el DOM).
 * - Aplica ancho máximo multilínea y ajusta su posición directamente sobre el DOM
 *   antes del pintado (`useLayoutEffect`) sin re-renders adicionales.
 */
export function Tooltip({
  content,
  enabled = true,
  position = "top",
  variant = "default",
  children,
  className = "",
}: TooltipProps) {
  const [visible, setVisible] = useState(false);

  const triggerRef = useRef<HTMLSpanElement | null>(null);
  const tooltipRef = useRef<HTMLSpanElement | null>(null);
  const arrowRef = useRef<HTMLSpanElement | null>(null);

  useLayoutEffect(() => {
    if (!visible) return;

    const updatePosition = () => {
      const triggerEl = triggerRef.current;
      const tooltipEl = tooltipRef.current;
      const arrowEl = arrowRef.current;
      if (!triggerEl || !tooltipEl || !arrowEl) return;

      const triggerRect = triggerEl.getBoundingClientRect();
      const tooltipWidth = tooltipEl.offsetWidth;
      const tooltipHeight = tooltipEl.offsetHeight;

      const triggerCenterX = triggerRect.left + triggerRect.width / 2;
      const idealLeft = triggerCenterX - tooltipWidth / 2;
      const idealRight = triggerCenterX + tooltipWidth / 2;

      let shiftX = 0;
      if (idealLeft < EDGE_MARGIN_PX) {
        shiftX = EDGE_MARGIN_PX - idealLeft;
      } else if (idealRight > window.innerWidth - EDGE_MARGIN_PX) {
        shiftX = window.innerWidth - EDGE_MARGIN_PX - idealRight;
      }

      const maxArrowOffset = Math.max(0, tooltipWidth / 2 - 12);
      const arrowOffsetX = Math.max(
        -maxArrowOffset,
        Math.min(maxArrowOffset, -shiftX)
      );

      let placement: "top" | "bottom" = position;
      if (
        position === "top" &&
        triggerRect.top - tooltipHeight - 10 < EDGE_MARGIN_PX
      ) {
        placement = "bottom";
      } else if (
        position === "bottom" &&
        triggerRect.bottom + tooltipHeight + 10 >
          window.innerHeight - EDGE_MARGIN_PX
      ) {
        placement = "top";
      }

      tooltipEl.style.left = `calc(50% + ${shiftX}px)`;
      arrowEl.style.left = `calc(50% + ${arrowOffsetX}px)`;

      if (placement === "top") {
        tooltipEl.style.top = "";
        tooltipEl.style.bottom = "100%";
        tooltipEl.style.marginTop = "";
        tooltipEl.style.marginBottom = "8px";
        arrowEl.style.top = "";
        arrowEl.style.bottom = "-4px";
      } else {
        tooltipEl.style.bottom = "";
        tooltipEl.style.top = "100%";
        tooltipEl.style.marginBottom = "";
        tooltipEl.style.marginTop = "8px";
        arrowEl.style.bottom = "";
        arrowEl.style.top = "-4px";
      }
    };

    updatePosition();
    window.addEventListener("resize", updatePosition);
    return () => {
      window.removeEventListener("resize", updatePosition);
    };
  }, [visible, content, position]);

  if (!enabled || !content) {
    return <>{children}</>;
  }

  const bgClass = VARIANT_BG[variant];

  return (
    <span
      ref={triggerRef}
      className={`relative inline-flex ${className}`}
      onMouseEnter={() => setVisible(true)}
      onMouseLeave={() => setVisible(false)}
      onFocus={() => setVisible(true)}
      onBlur={() => setVisible(false)}
    >
      {children}

      {visible && (
        <span
          ref={tooltipRef}
          role="tooltip"
          className={[
            "pointer-events-none absolute -translate-x-1/2 z-50 w-max max-w-[min(240px,calc(100vw-24px))] whitespace-normal break-words text-center rounded-[6px] px-3 py-1.5 text-[12px] font-medium leading-snug text-white shadow-lg animate-tooltip-in",
            bgClass,
          ].join(" ")}
        >
          {content}
          <span
            ref={arrowRef}
            aria-hidden="true"
            className={[
              "absolute -translate-x-1/2 h-2 w-2 rotate-45",
              bgClass,
            ].join(" ")}
          />
        </span>
      )}
    </span>
  );
}
