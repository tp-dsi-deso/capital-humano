"use client";

import React, { useEffect } from "react";
import { createPortal } from "react-dom";
import {
  AlertCircleIcon,
  CheckIcon,
  ClearXIcon,
  InfoBubbleIcon,
  RefreshIcon,
} from "./Icons";
import { Button } from "./Button";

export type FeedbackModalVariant = "error" | "info" | "success";

export interface FeedbackModalProps {
  open: boolean;
  variant?: FeedbackModalVariant;
  title: string;
  message: React.ReactNode;
  iconOverride?: "refresh";
  onClose: () => void;
}

const MODAL_VARIANT_STYLES: Record<
  FeedbackModalVariant,
  { border: string; iconColor: string }
> = {
  error: {
    border: "border-[var(--estado-error-fuerte)]",
    iconColor: "text-[var(--estado-error-fuerte)]",
  },
  info: {
    border: "border-[var(--brand-primario-fuerte)]",
    iconColor: "text-[var(--brand-primario-fuerte)]",
  },
  success: {
    border: "border-[var(--estado-exito-fuerte)]",
    iconColor: "text-[var(--estado-exito-fuerte)]",
  },
};

/**
 * Modal de feedback informativo / error / éxito.
 * Renderiza mediante portal sobre `document.body` para cubrir siempre toda la pantalla
 * (incluyendo Navbar y encabezados) y se cierra con clic o cualquier tecla.
 */
export function FeedbackModal({
  open,
  variant = "info",
  title,
  message,
  iconOverride,
  onClose,
}: FeedbackModalProps) {
  useEffect(() => {
    if (!open) return;

    const handleKeyDown = (e: KeyboardEvent) => {
      if (["Shift", "Control", "Alt", "Meta"].includes(e.key)) return;
      e.preventDefault();
      onClose();
    };

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";

    const timer = window.setTimeout(() => {
      window.addEventListener("keydown", handleKeyDown);
    }, 80);

    return () => {
      document.body.style.overflow = previousOverflow;
      window.clearTimeout(timer);
      window.removeEventListener("keydown", handleKeyDown);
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
    return <InfoBubbleIcon size={22} className={style.iconColor} />;
  };

  return createPortal(
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="feedback-modal-title"
      onClick={onClose}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-[2px] cursor-pointer animate-modal-backdrop"
    >
      <div
        onClick={onClose}
        className={`w-full max-w-[490px] rounded-[6px] border-2 ${style.border} bg-[var(--superficie-primaria)] px-6 pt-5 pb-3.5 shadow-2xl animate-modal-panel`}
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

        <p className="leyenda mt-3.5 text-center select-none">
          Presionar cualquier botón para continuar
        </p>
      </div>
    </div>,
    document.body
  );
}

export interface ConfirmModalProps {
  open: boolean;
  title: string;
  message: React.ReactNode;
  variant?: "default" | "success";
  cancelLabel?: string;
  confirmLabel?: string;
  confirmVariant?: "primary" | "danger" | "success";
  onCancel: () => void;
  onConfirm: () => void;
  loading?: boolean;
}

export function ConfirmModal({
  open,
  title,
  message,
  variant = "default",
  cancelLabel = "Cancelar",
  confirmLabel = "Confirmar",
  confirmVariant = "primary",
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

  const isSuccess = variant === "success";

  return createPortal(
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="confirm-modal-title"
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-[2px] animate-modal-backdrop"
    >
      <div
        className={`w-full max-w-[520px] rounded-[6px] border-2 ${
          isSuccess
            ? "border-[var(--estado-exito-fuerte)]"
            : "border-[var(--brand-primario-fuerte)]"
        } bg-[var(--superficie-primaria)] px-6 py-5 shadow-2xl animate-modal-panel`}
      >
        <div className="flex items-center gap-3 mb-4">
          {isSuccess ? (
            <CheckIcon
              size={24}
              className="text-[var(--estado-exito-fuerte)] shrink-0"
            />
          ) : (
            <AlertCircleIcon
              size={24}
              className="text-[var(--brand-primario-fuerte)] shrink-0"
            />
          )}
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
          <Button variant="secondary" onClick={onCancel} disabled={loading}>
            {cancelLabel}
          </Button>
          <Button
            variant={confirmVariant}
            onClick={onConfirm}
            disabled={loading}
          >
            {loading ? "Procesando..." : confirmLabel}
          </Button>
        </div>
      </div>
    </div>,
    document.body
  );
}
