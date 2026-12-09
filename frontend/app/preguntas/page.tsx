import React, { Suspense } from "react";
import { LoadingState } from "@/components/ui/LoadingState";
import { PantallaGestionPreguntas } from "@/features/preguntas/PantallaGestionPreguntas";

export default function GestionPreguntasPage() {
  return (
    <Suspense
      fallback={
        <LoadingState
          title="Cargando gestor de preguntas..."
          className="bg-preguntas-surface"
        />
      }
    >
      <PantallaGestionPreguntas />
    </Suspense>
  );
}