import React, { Suspense } from "react";
import { PantallaGestionPreguntas } from "@/features/preguntas/PantallaGestionPreguntas";

export default function GestionPreguntasPage() {
  return (
    <Suspense
      fallback={
        <div className="min-h-screen flex items-center justify-center bg-preguntas-surface text-[var(--texto-secundario)]">
          Cargando gestor de preguntas...
        </div>
      }
    >
      <PantallaGestionPreguntas />
    </Suspense>
  );
}
