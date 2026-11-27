"use client";

import React from "react";
import { FeedbackModal } from "./FeedbackModal";

export interface FuncionalidadPendienteModalProps {
  open: boolean;
  /** Nombre opcional de la funcionalidad solicitada (ej. "Agregar pregunta") */
  funcionalidad?: string | null;
  onClose: () => void;
}

/**
 * Modal reutilizable para informar que una funcionalidad todavía no fue implementada.
 */
export function FuncionalidadPendienteModal({
  open,
  funcionalidad,
  onClose,
}: FuncionalidadPendienteModalProps) {
  const mensaje = funcionalidad
    ? `Todavía falta la implementación de la funcionalidad "${funcionalidad}".`
    : "Todavía falta la implementación de esta funcionalidad.";

  return (
    <FeedbackModal
      open={open}
      variant="info"
      title="Funcionalidad en desarrollo"
      message={mensaje}
      onClose={onClose}
    />
  );
}
