"use client";

import React from "react";
import { ConfirmModal } from "./FeedbackModal";

export interface UnsavedChangesModalProps {
  open: boolean;
  title?: string;
  message?: string;
  stayLabel?: string;
  discardLabel?: string;
  onStay: () => void;
  onDiscard: () => void;
}

export function UnsavedChangesModal({
  open,
  title = "Cambios sin guardar",
  message = "Todos los cambios realizados hasta ahora serán descartados. ¿Desea salir de todos modos?",
  stayLabel = "Seguir editando",
  discardLabel = "Descartar y salir",
  onStay,
  onDiscard,
}: UnsavedChangesModalProps) {
  return (
    <ConfirmModal
      open={open}
      title={title}
      message={message}
      cancelLabel={stayLabel}
      confirmLabel={discardLabel}
      confirmVariant="danger"
      onCancel={onStay}
      onConfirm={onDiscard}
    />
  );
}
