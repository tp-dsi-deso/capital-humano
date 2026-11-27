"use client";

import React, { useEffect, useLayoutEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";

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
const GAP_PX = 8;

/**
 * Tooltip estilizado del UI Kit Capital Humano.
 * - Se renderiza mediante Portal sobre `document.body` con posicionamiento `fixed`,
 *   evitando cualquier recorte por contenedores con `overflow-x-auto` u `overflow-hidden`
 *   (tablas, tarjetas, modales).
 * - Calcula su posición y el desplazamiento de la flecha antes del pintado (`useLayoutEffect`)
 *   sin salirse del viewport.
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

  useEffect(() => {
    if (!enabled) setVisible(false);
  }, [enabled]);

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
      const minLeft = EDGE_MARGIN_PX;
      const maxLeft = Math.max(
        EDGE_MARGIN_PX,
        window.innerWidth - EDGE_MARGIN_PX - tooltipWidth
      );
      const finalLeft = Math.max(
        minLeft,
        Math.min(maxLeft, triggerCenterX - tooltipWidth / 2)
      );

      let placement: "top" | "bottom" = position;
      if (
        position === "top" &&
        triggerRect.top - tooltipHeight - GAP_PX < EDGE_MARGIN_PX
      ) {
        placement = "bottom";
      } else if (
        position === "bottom" &&
        triggerRect.bottom + tooltipHeight + GAP_PX >
          window.innerHeight - EDGE_MARGIN_PX
      ) {
        placement = "top";
      }

      const finalTop =
        placement === "top"
          ? Math.max(EDGE_MARGIN_PX, triggerRect.top - tooltipHeight - GAP_PX)
          : Math.min(
              window.innerHeight - EDGE_MARGIN_PX - tooltipHeight,
              triggerRect.bottom + GAP_PX
            );

      const rawArrowLeft = triggerCenterX - finalLeft;
      const arrowLeft = Math.max(
        10,
        Math.min(Math.max(10, tooltipWidth - 10), rawArrowLeft)
      );

      tooltipEl.style.left = `${finalLeft}px`;
      tooltipEl.style.top = `${finalTop}px`;
      arrowEl.style.left = `${arrowLeft}px`;

      if (placement === "top") {
        arrowEl.style.top = "";
        arrowEl.style.bottom = "-4px";
      } else {
        arrowEl.style.bottom = "";
        arrowEl.style.top = "-4px";
      }
    };

    updatePosition();
    window.addEventListener("resize", updatePosition);
    window.addEventListener("scroll", updatePosition, true);
    return () => {
      window.removeEventListener("resize", updatePosition);
      window.removeEventListener("scroll", updatePosition, true);
    };
  }, [visible, content, position]);

  if (!enabled || !content) {
    return <>{children}</>;
  }

  const bgClass = VARIANT_BG[variant];

  return (
    <>
      <span
        ref={triggerRef}
        className={`relative inline-flex ${className}`}
        onMouseEnter={() => setVisible(true)}
        onMouseLeave={() => setVisible(false)}
        onFocus={() => setVisible(true)}
        onBlur={() => setVisible(false)}
      >
        {children}
      </span>

      {visible &&
        typeof document !== "undefined" &&
        createPortal(
          <span
            ref={tooltipRef}
            role="tooltip"
            style={{ left: -9999, top: -9999 }}
            className={[
              "pointer-events-none fixed z-[70] w-max max-w-[min(250px,calc(100vw-24px))] whitespace-normal break-words text-center rounded-[6px] px-3 py-1.5 text-[12px] font-medium leading-snug text-white shadow-lg animate-tooltip-in",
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
          </span>,
          document.body
        )}
    </>
  );
}
