import React from "react";
import { LoadingState } from "@/components/ui/LoadingState";

/**
 * Pantalla de carga global que Next.js muestra automáticamente
 * durante las transiciones entre rutas de la aplicación.
 */
export default function Loading() {
  return (
    <LoadingState
      title="Cargando..."
      subtitle="Preparando la pantalla solicitada."
    />
  );
}
