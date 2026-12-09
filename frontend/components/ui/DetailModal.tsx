"use client";

import React, { useEffect } from "react";
import { createPortal } from "react-dom";
import { Button } from "./Button";

export interface DetailModalProps {
  open: boolean;
  title: string;
  titleIcon?: React.ReactNode;
  onClose: () => void;
  variant?: "default" | "danger";
  /** Encabezado fijo opcional dentro del contenedor unificado (ej. Puesto y Empresa) */
  headerContent?: React.ReactNode;
  /** Contenido principal scrolleable */
  children: React.ReactNode;
  /** Pie de resumen fijo siempre visible sin necesidad de scrollear */
  summaryFooter?: React.ReactNode;
  /** Banner informativo/estado opcional debajo del recuadro */
  footerNote?: React.ReactNode;
  footerNoteVariant?: "neutral" | "success" | "error";
  /** Acciones personalizadas en el pie. Si se omite, muestra el botón Cerrar */
  actions?: React.ReactNode;
  closeLabel?: string;
  maxWidthClassName?: string;
  disableBackdropClose?: boolean;
}

export function DetailModal({
  open,
  title,
  titleIcon,
  onClose,
  variant = "default",
  headerContent,
  children,
  summaryFooter,
  footerNote,
  footerNoteVariant = "neutral",
  actions,
  closeLabel = "Cerrar",
  maxWidthClassName = "max-w-[760px]",
  disableBackdropClose = false,
}: DetailModalProps) {
  useEffect(() => {
    if (!open) return;

    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape" && !disableBackdropClose) {
        e.preventDefault();
        onClose();
      }
    };

    const previousOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    window.addEventListener("keydown", handleKeyDown);

    return () => {
      document.body.style.overflow = previousOverflow;
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [open, onClose, disableBackdropClose]);

  if (!open || typeof document === "undefined") return null;

  const isDanger = variant === "danger";

  return createPortal(
    <div
      role="dialog"
      aria-modal="true"
      aria-labelledby="detail-modal-title"
      onClick={() => {
        if (!disableBackdropClose) onClose();
      }}
      className="fixed inset-0 z-50 flex items-center justify-center bg-black/50 p-4 backdrop-blur-[2px] animate-modal-backdrop"
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className={`w-full ${maxWidthClassName} max-h-[85dvh] flex flex-col rounded-[8px] border-[3px] ${
          isDanger
            ? "border-[var(--modal-borde-error)]"
            : "border-[var(--modal-borde-info)]"
        } bg-[var(--superficie-primaria)] px-5 sm:px-6 py-5 shadow-[var(--sombra-modal)] animate-modal-panel`}
      >
        <h2
          id="detail-modal-title"
          className={`titulo-h2 text-[21px] sm:text-[23px] mb-4 shrink-0 flex items-center gap-2.5 ${
            isDanger
              ? "text-[var(--estado-error-fuerte)]"
              : "text-[var(--brand-primario-fuerte)]"
          }`}
        >
          {titleIcon && (
            <span className="inline-flex items-center shrink-0">
              {titleIcon}
            </span>
          )}
          <span>{title}</span>
        </h2>

        <div
          className={`flex-1 min-h-0 flex flex-col rounded-[6px] border ${
            isDanger
              ? "border-[var(--estado-error-fuerte)]/40"
              : "border-[var(--borde-medio)]"
          } bg-[var(--superficie-secundaria)] overflow-hidden`}
        >
          {headerContent && (
            <div className="shrink-0 border-b border-[var(--borde-suave)] px-4 sm:px-5 py-3.5 bg-[var(--superficie-secundaria)]">
              {headerContent}
            </div>
          )}

          <div className="flex-1 min-h-0 overflow-y-auto px-4 sm:px-5 py-2 bg-[var(--superficie-secundaria)]">
            {children}
          </div>

          {summaryFooter && (
            <div
              className={`shrink-0 border-t border-[var(--borde-suave)] bg-[var(--superficie-secundaria)] px-4 sm:px-5 py-2.5 flex items-center justify-end text-[14px] font-medium ${
                isDanger
                  ? "text-[var(--texto-primario)]"
                  : "text-[var(--brand-primario-fuerte)]"
              }`}
            >
              {summaryFooter}
            </div>
          )}
        </div>

        {footerNote && (
          <div
            className={[
              "mt-3.5 rounded-[4px] border px-4 py-2.5 text-center text-[14px] font-medium shrink-0",
              footerNoteVariant === "success"
                ? "border-[var(--estado-exito-fuerte)] bg-[var(--superficie-exito-sutil)] text-[var(--estado-exito-fuerte)]"
                : footerNoteVariant === "error"
                  ? "border-[var(--estado-error-fuerte)] bg-[var(--superficie-error-sutil)] text-[var(--estado-error-fuerte)]"
                  : "border-[var(--borde-medio)] bg-[var(--superficie-secundaria)] text-[var(--texto-primario)]",
            ].join(" ")}
          >
            {footerNote}
          </div>
        )}

        <div className="mt-4 flex flex-wrap items-center justify-end gap-3 shrink-0">
          {actions ? (
            actions
          ) : (
            <Button
              variant="secondary"
              onClick={onClose}
              className="min-w-[108px]"
            >
              {closeLabel}
            </Button>
          )}
        </div>
      </div>
    </div>,
    document.body,
  );
}
