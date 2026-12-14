"use client";

import React, { useEffect, useRef } from "react";
import { createPortal } from "react-dom";
import {
  AlertCircleIcon,
  CheckIcon,
  ClearXIcon,
  HandStopIcon,
  InfoBubbleIcon,
  RefreshIcon,
} from "./Icons";
import { Button, type ButtonVariant } from "./Button";

/**
 * Variantes del modal de feedback simple (un solo botón "Aceptar"):
 * - error:   acción intentada que falló (1)
 * - info:    aviso informativo que no requiere decisión (2)
 * - success: decisión tomada con resultado exitoso (3)
 * - warning: acción bloqueada o inválida de antemano (4)
 */
export type FeedbackModalVariant = "error" | "info" | "success" | "warning";

export interface FeedbackModalProps {
  open: boolean;
  variant?: FeedbackModalVariant;
  title: string;
  message: React.ReactNode;
  acceptLabel?: string;
  iconOverride?: "refresh";
  onClose: () => void;
}

const MODAL_VARIANT_STYLES: Record<
  FeedbackModalVariant,
  { border: string; iconColor: string; buttonVariant: ButtonVariant }
> = {
  error: {
    border: "border-[var(--modal-borde-error)]",
    iconColor: "text-[var(--estado-error-fuerte)]",
    buttonVariant: "danger",
  },
  info: {
    border: "border-[var(--modal-borde-info)]",
    iconColor: "text-[var(--brand-primario-fuerte)]",
    buttonVariant: "primary",
  },
  success: {
    border: "border-[var(--modal-borde-exito)]",
    iconColor: "text-[var(--estado-exito-fuerte)]",
    buttonVariant: "success",
  },
  warning: {
    border: "border-[var(--modal-borde-advertencia)]",
    iconColor: "text-[var(--estado-advertencia-fuerte)]",
    buttonVariant: "warning",
  },
};

/**
 * Modal de feedback simple (categorías 1 a 4).
 * Renderiza mediante portal sobre `document.body` y se cierra con el botón
 * "Aceptar" o las teclas Escape / Enter.
 */
export function FeedbackModal({
  open,
  variant = "info",
  title,
  message,
  acceptLabel = "Aceptar",
  iconOverride,
  onClose,
}: FeedbackModalProps) {
  const panelRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    if (!open) return;

    const previousOverflow = document.body.style.overflow;
    const previousFocus = document.activeElement as HTMLElement | null;
    document.body.style.overflow = "hidden";

    const handleKeyDown = (e: KeyboardEvent) => {
      // Ignora repeticiones del SO si la tecla quedó presionada desde la acción anterior.
      if (e.repeat) return;
      if (e.key === "Escape" || e.key === "Enter") {
        e.preventDefault();
        e.stopPropagation();
        onClose();
      }
    };

    // Difiere foco y listener al siguiente frame para no capturar el Enter que abrió el modal.
    let listenerActivo = false;
    const rafId = window.requestAnimationFrame(() => {
      panelRef.current?.focus();
      window.addEventListener("keydown", handleKeyDown, true);
      listenerActivo = true;
    });

    return () => {
      window.cancelAnimationFrame(rafId);
      if (listenerActivo) {
        window.removeEventListener("keydown", handleKeyDown, true);
      }
      document.body.style.overflow = previousOverflow;
      previousFocus?.focus?.();
    };
  }, [open, onClose]);

  if (!open || typeof document === "undefined") return null;

  const style = MODAL_VARIANT_STYLES[variant];

  const renderIcon = () => {
    if (iconOverride === "refresh") {
      return <RefreshIcon size={22} className={style.iconColor} />;
    }
    if (variant === "error") {
      return <ClearXIcon size={18} className={style.iconColor} />;
    }
    if (variant === "success") {
      return <CheckIcon size={22} className={style.iconColor} />;
    }
    if (variant === "warning") {
      return <HandStopIcon size={22} className={style.iconColor} />;
    }
    return <InfoBubbleIcon size={22} className={style.iconColor} />;
  };

  return createPortal(
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="feedback-modal-title"
      onClick={onClose}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-[2px] animate-modal-backdrop"
    >
      {/* stopPropagation evita que un clic dentro del panel cierre el modal por accidente */}
      <div
        onClick={(e) => e.stopPropagation()}
        className={`w-full max-w-[490px] rounded-[8px] border-[3px] ${style.border} bg-[var(--superficie-primaria)] px-6 py-5 shadow-[var(--sombra-modal)] animate-modal-panel`}
      >
        <div className="flex items-center gap-3 mb-4">
          <span className="inline-flex items-center justify-center shrink-0">
            {renderIcon()}
          </span>
          <h2
            id="feedback-modal-title"
            className="titulo-h2 text-[var(--texto-primario)] text-[22px]"
          >
            {title}
          </h2>
        </div>

        <div className="rounded-[6px] bg-[var(--superficie-secundaria)] px-4 py-3.5 text-[15px] leading-relaxed text-[var(--texto-primario)]">
          {message}
        </div>

        <div className="mt-5 flex items-center justify-end">
          <Button variant={style.buttonVariant} onClick={onClose}>
            {acceptLabel}
          </Button>
        </div>
      </div>
    </div>,
    document.body,
  );
}

/**
 * Variantes del modal de confirmación (botones "Cancelar" y "Confirmar"):
 * - default / info: confirmación informativa estándar (5)
 * - warning:        confirmación de advertencia con consecuencia (6)
 * - success:        acción exitosa que ofrece un paso adicional (7)
 */
export type ConfirmModalVariant = "default" | "info" | "warning" | "success";

export interface ConfirmModalProps {
  open: boolean;
  title: string;
  message: React.ReactNode;
  variant?: ConfirmModalVariant;
  cancelLabel?: string;
  confirmLabel?: string;
  /** Permite sobrescribir el color del botón confirmar (ej. "danger" en acciones destructivas) */
  confirmVariant?: ButtonVariant;
  onCancel: () => void;
  onConfirm: () => void;
  loading?: boolean;
}

const CONFIRM_VARIANT_STYLES: Record<
  ConfirmModalVariant,
  {
    border: string;
    iconColor: string;
    cancelVariant: ButtonVariant;
    defaultConfirmVariant: ButtonVariant;
  }
> = {
  default: {
    border: "border-[var(--modal-borde-info)]",
    iconColor: "text-[var(--brand-primario-fuerte)]",
    cancelVariant: "secondary",
    defaultConfirmVariant: "primary",
  },
  info: {
    border: "border-[var(--modal-borde-info)]",
    iconColor: "text-[var(--brand-primario-fuerte)]",
    cancelVariant: "secondary",
    defaultConfirmVariant: "primary",
  },
  warning: {
    border: "border-[var(--modal-borde-advertencia)]",
    iconColor: "text-[var(--estado-advertencia-fuerte)]",
    cancelVariant: "warning-outline",
    defaultConfirmVariant: "warning",
  },
  success: {
    border: "border-[var(--modal-borde-exito)]",
    iconColor: "text-[var(--estado-exito-fuerte)]",
    cancelVariant: "success-outline",
    defaultConfirmVariant: "success",
  },
};

/**
 * Modal de confirmación que requiere decisión explícita del usuario (categorías 5 a 7).
 */
export function ConfirmModal({
  open,
  title,
  message,
  variant = "default",
  cancelLabel = "Cancelar",
  confirmLabel = "Confirmar",
  confirmVariant,
  onCancel,
  onConfirm,
  loading = false,
}: ConfirmModalProps) {
  useEffect(() => {
    if (!open) return;
    const handleEsc = (e: KeyboardEvent) => {
      if (e.key === "Escape" && !loading) {
        onCancel();
      }
    };
    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    window.addEventListener("keydown", handleEsc);
    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener("keydown", handleEsc);
    };
  }, [open, loading, onCancel]);

  if (!open || typeof document === "undefined") return null;

  const style = CONFIRM_VARIANT_STYLES[variant];
  const resolvedConfirmVariant = confirmVariant ?? style.defaultConfirmVariant;

  const renderIcon = () => {
    if (variant === "success") {
      return <CheckIcon size={24} className={`${style.iconColor} shrink-0`} />;
    }
    if (variant === "warning") {
      return (
        <HandStopIcon size={24} className={`${style.iconColor} shrink-0`} />
      );
    }
    return (
      <AlertCircleIcon size={24} className={`${style.iconColor} shrink-0`} />
    );
  };

  return createPortal(
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="confirm-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-[2px] animate-modal-backdrop"
    >
      <div
        className={`w-full max-w-[520px] rounded-[8px] border-[3px] ${style.border} bg-[var(--superficie-primaria)] px-6 py-5 shadow-[var(--sombra-modal)] animate-modal-panel`}
      >
        <div className="flex items-center gap-3 mb-4">
          {renderIcon()}
          <h2
            id="confirm-modal-title"
            className="titulo-h2 text-[var(--texto-primario)] text-[22px]"
          >
            {title}
          </h2>
        </div>

        <div className="rounded-[6px] bg-[var(--superficie-secundaria)] px-4 py-3.5 text-[15px] leading-relaxed text-[var(--texto-primario)]">
          {message}
        </div>

        <div className="mt-5 flex items-center justify-end gap-3">
          <Button
            variant={style.cancelVariant}
            onClick={onCancel}
            disabled={loading}
          >
            {cancelLabel}
          </Button>
          <Button
            variant={resolvedConfirmVariant}
            onClick={onConfirm}
            disabled={loading}
          >
            {loading ? "Procesando..." : confirmLabel}
          </Button>
        </div>
      </div>
    </div>,
    document.body,
  );
}