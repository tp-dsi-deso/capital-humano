"use client";

import React, { Suspense } from "react";
import { useParams } from "next/navigation";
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
        <div className="min-h-screen flex items-center justify-center bg-preguntas-surface text-[var(--texto-secundario)]">
          Cargando pregunta...
        </div>
      }
    >
      <EditarPreguntaContent />
    </Suspense>
  );
}
