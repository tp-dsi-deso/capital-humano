"use client";

import React, { Suspense } from "react";
import { useParams } from "next/navigation";
import { LoadingState } from "@/components/ui";
import { FormularioPregunta } from "@/features/preguntas/FormularioPregunta";

function EditarPreguntaContent() {
  const params = useParams<{ id: string }>();
  const preguntaId = Number(params?.id);

  return <FormularioPregunta mode="modificar" preguntaId={preguntaId} />;
}

export default function EditarPreguntaPage() {
  return (
    <Suspense
      fallback={
        <LoadingState
          title="Cargando pregunta..."
          className="bg-preguntas-surface"
        />
      }
    >
      <EditarPreguntaContent />
    </Suspense>
  );
}
