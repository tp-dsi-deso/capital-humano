import React, { Suspense } from "react";
import { LoadingState } from "@/components/ui";
import { PantallaLogin } from "@/features/auth/PantallaLogin";

export default function HomePage() {
  return (
    <Suspense
      fallback={
        <LoadingState
          title="Cargando inicio de sesión..."
          className="min-h-screen bg-[var(--superficie-primaria)]"
        />
      }
    >
      <PantallaLogin />
    </Suspense>
  );
}
