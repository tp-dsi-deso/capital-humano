"use client";

import React, { Suspense } from "react";
import { useSearchParams } from "next/navigation";
import { LoadingState } from "@/components/ui";
import { FormularioPregunta } from "@/features/preguntas/FormularioPregunta";

function AltaPreguntaContent() {
  const searchParams = useSearchParams();

  const factorIdRaw = Number(searchParams.get("factorId") || "");
  const competenciaIdRaw = Number(searchParams.get("competenciaId") || "");

  const initialFactorId =
    Number.isFinite(factorIdRaw) && factorIdRaw > 0 ? factorIdRaw : null;
  const initialCompetenciaId =
    Number.isFinite(competenciaIdRaw) && competenciaIdRaw > 0
      ? competenciaIdRaw
      : null;

  return (
    <FormularioPregunta
      mode="alta"
      initialCompetenciaId={initialCompetenciaId}
      initialFactorId={initialFactorId}
    />
  );
}

export default function AltaPreguntaPage() {
  return (
    <Suspense
      fallback={
        <LoadingState
          title="Cargando formulario de pregunta..."
          className="bg-preguntas-surface"
        />
      }
    >
      <AltaPreguntaContent />
    </Suspense>
  );
}
