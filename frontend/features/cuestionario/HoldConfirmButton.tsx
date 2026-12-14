"use client";

import React, { useCallback, useEffect, useRef, useState } from "react";
import { Tooltip } from "@/components/ui";

export interface HoldConfirmButtonProps {
  children: React.ReactNode;
  variant?: "primary" | "success";
  durationMs?: number;
  disabled?: boolean;
  softDisabled?: boolean;
  loading?: boolean;
  loadingLabel?: string;
  onConfirm: () => void;
  onSoftDisabledClick?: () => void;
  onShortClick?: () => void;
  className?: string;
}

const VARIANT_CLASSES: Record<
  "primary" | "success",
  { enabled: string; disabled: string; progressFill: string }
> = {
  primary: {
    enabled:
      "bg-[var(--brand-primario-fuerte)] text-white hover:bg-[var(--brand-primario-hover)]",
    disabled: "bg-[var(--brand-primario-disabled)] text-white",
    progressFill: "bg-white/28",
  },
  success: {
    enabled:
      "bg-[var(--estado-exito-fuerte)] text-white hover:bg-[var(--estado-exito-hover)]",
    disabled: "bg-[var(--estado-exito-disabled)] text-white",
    progressFill: "bg-white/28",
  },
};

/**
 * Botón con confirmación por pulsación sostenida (por defecto 1 s).
 * - Si está en `softDisabled`, un clic normal ejecuta `onSoftDisabledClick`
 *   inmediatamente para mostrar validaciones (sin exigir mantener presionado).
 * - Soporta mouse, touch y teclado (mantener `Enter` o `Space`).
 */
export function HoldConfirmButton({
  children,
  variant = "primary",
  durationMs = 1000,
  disabled = false,
  softDisabled = false,
  loading = false,
  loadingLabel = "Procesando...",
  onConfirm,
  onSoftDisabledClick,
  onShortClick,
  className = "",
}: HoldConfirmButtonProps) {
  const [holding, setHolding] = useState(false);
  const [progress, setProgress] = useState(0);

  const rafRef = useRef<number | null>(null);
  const startTimeRef = useRef<number | null>(null);
  const completedRef = useRef(false);
  const holdingRef = useRef(false);

  const cancelarHold = useCallback(
    (notificarClickCorto: boolean) => {
      if (rafRef.current !== null) {
        window.cancelAnimationFrame(rafRef.current);
        rafRef.current = null;
      }
      const estabaSosteniendo = holdingRef.current;
      const completo = completedRef.current;

      holdingRef.current = false;
      startTimeRef.current = null;
      completedRef.current = false;
      setHolding(false);
      setProgress(0);

      if (notificarClickCorto && estabaSosteniendo && !completo) {
        onShortClick?.();
      }
    },
    [onShortClick],
  );

  useEffect(() => {
    return () => {
      if (rafRef.current !== null) {
        window.cancelAnimationFrame(rafRef.current);
      }
    };
  }, []);

  useEffect(() => {
    if (disabled || loading || softDisabled) {
      cancelarHold(false);
    }
  }, [disabled, loading, softDisabled, cancelarHold]);

  const iniciarHold = () => {
    if (disabled || loading) return;
    if (softDisabled) {
      onSoftDisabledClick?.();
      return;
    }
    if (holdingRef.current) return;

    holdingRef.current = true;
    completedRef.current = false;
    startTimeRef.current = performance.now();
    setHolding(true);
    setProgress(0);

    const tick = (now: number) => {
      if (!holdingRef.current || startTimeRef.current === null) return;
      const elapsed = now - startTimeRef.current;
      const ratio = Math.min(1, elapsed / durationMs);
      setProgress(ratio);

      if (ratio >= 1) {
        completedRef.current = true;
        holdingRef.current = false;
        rafRef.current = null;
        startTimeRef.current = null;
        setHolding(false);
        setProgress(0);
        onConfirm();
        return;
      }

      rafRef.current = window.requestAnimationFrame(tick);
    };

    rafRef.current = window.requestAnimationFrame(tick);
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (e.button !== 0 && e.pointerType === "mouse") return;
    iniciarHold();
  };

  const handleKeyDown = (e: React.KeyboardEvent<HTMLButtonElement>) => {
    if (e.key !== "Enter" && e.key !== " ") return;
    e.preventDefault();
    if (e.repeat) return;
    iniciarHold();
  };

  const handleKeyUp = (e: React.KeyboardEvent<HTMLButtonElement>) => {
    if (e.key !== "Enter" && e.key !== " ") return;
    e.preventDefault();
    cancelarHold(true);
  };

  const isVisuallyDisabled = Boolean(disabled || loading || softDisabled);
  const styles = VARIANT_CLASSES[variant];

  return (
    <Tooltip
      content="Mantener presionado"
      enabled={!isVisuallyDisabled && !holding}
    >
      <button
        type="button"
        disabled={disabled || loading}
        aria-disabled={isVisuallyDisabled || undefined}
        onPointerDown={handlePointerDown}
        onPointerUp={() => cancelarHold(true)}
        onPointerLeave={() => cancelarHold(false)}
        onPointerCancel={() => cancelarHold(false)}
        onKeyDown={handleKeyDown}
        onKeyUp={handleKeyUp}
        onBlur={() => cancelarHold(false)}
        onContextMenu={(e) => {
          if (holding) e.preventDefault();
        }}
        className={[
          "relative overflow-hidden inline-flex items-center justify-center rounded-[8px] px-6 py-2.5 text-[16px] font-medium leading-none transition-colors duration-150 select-none touch-none ch-shadow-btn border border-transparent",
          isVisuallyDisabled
            ? `${styles.disabled} ${
                disabled || loading ? "cursor-not-allowed" : "cursor-pointer"
              }`
            : `${styles.enabled} cursor-pointer`,
          holding ? "scale-[0.99]" : "",
          className,
        ].join(" ")}
      >
        {/* Barra de relleno progresivo durante la pulsación sostenida */}
        <span
          aria-hidden="true"
          style={{ width: `${Math.round(progress * 100)}%` }}
          className={`pointer-events-none absolute inset-y-0 left-0 ${styles.progressFill}`}
        />

        {/* Grid 1x1: mantiene el ancho original del botón para que no se achique al pasar a "Mantener" */}
        <span className="relative z-10 grid place-items-center">
          <span
            className={`col-start-1 row-start-1 inline-flex items-center gap-2 ${
              loading || holding ? "invisible" : ""
            }`}
          >
            {children}
          </span>
          {(loading || holding) && (
            <span className="col-start-1 row-start-1 inline-flex items-center gap-2">
              {loading ? loadingLabel : "Mantener"}
            </span>
          )}
        </span>
      </button>
    </Tooltip>
  );
}
