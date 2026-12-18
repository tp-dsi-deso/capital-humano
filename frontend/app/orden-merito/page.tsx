"use client";

import React, { Suspense } from "react";
import { useSearchParams } from "next/navigation";
import { LoadingState } from "@/components/ui";
import { RequiereConsultor } from "@/features/auth/RequiereConsultor";
import { OrdenMeritoWizard } from "@/features/orden-merito/OrdenMeritoWizard";

// Valida que un parámetro de la URL sea un identificador entero positivo.
function parsearIdPositivo(valor: string | null): number | null {
  if (!valor) return null;
  const numero = Number(valor);
  return Number.isInteger(numero) && numero > 0 ? numero : null;
}

// Lee puestoId y evaluacionId de la URL para habilitar la entrada directa al Paso 3.
function OrdenMeritoConParametros() {
  const searchParams = useSearchParams();
  const initialPuestoId = parsearIdPositivo(searchParams.get("puestoId"));
  const initialEvaluacionId = parsearIdPositivo(
    searchParams.get("evaluacionId"),
  );

  return (
    <OrdenMeritoWizard
      initialPuestoId={initialPuestoId}
      initialEvaluacionId={initialEvaluacionId}
    />
  );
}

// Envuelve el componente en Suspense porque Next.js lo exige al usar useSearchParams.
export default function OrdenMeritoPage() {
  return (
    <RequiereConsultor>
      <Suspense
        fallback={
          <LoadingState
            title="Cargando orden de mérito..."
            className="bg-orden-merito-surface"
          />
        }
      >
        <OrdenMeritoConParametros />
      </Suspense>
    </RequiereConsultor>
  );
}