"use client";

import React from "react";
import { useRouter } from "next/navigation";
import { Button, Card, Navbar, PlusIcon } from "@/components/ui";

export default function HomePage() {
  const router = useRouter();

  return (
    <div className="min-h-screen flex flex-col">
      <Navbar
        activeSection="inicio"
        onNavigate={(href) => router.push(href)}
      />

      <main className="mx-auto w-full max-w-[1360px] flex-1 px-4 sm:px-6 lg:px-8 py-8 flex flex-col gap-6">
        <div className="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
          <div>
            <h1 className="titulo-h1 text-[var(--texto-primario)]">
              Panel de Consultor
            </h1>
            <p className="cuerpo-regular text-[var(--texto-secundario)] mt-1">
              Sistema de Gestión de Evaluaciones de Perfiles — Capital Humano.
            </p>
          </div>

          <Button
            variant="primary"
            leftIcon={<PlusIcon size={12} />}
            onClick={() => router.push("/evaluar-candidatos")}
          >
            Evaluar candidatos
          </Button>
        </div>

        <Card className="bg-white max-w-[680px] flex flex-col justify-between gap-4">
          <div className="space-y-1.5">
            <span className="inline-flex items-center rounded-full bg-[var(--brand-primario-fuerte)]/10 px-3 py-1 text-[12px] font-semibold text-[var(--brand-primario-fuerte)]">
              Caso de Uso 025
            </span>
            <h2 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
              Evaluar candidatos
            </h2>
            <p className="cuerpo-pequeno text-[var(--texto-secundario)]">
              Busque candidatos por criterios y estado, seleccione el puesto y
              valide sus competencias y factores para generar cuestionarios con
              claves alfanuméricas de 8 caracteres.
            </p>
          </div>
          <div className="flex justify-end">
            <Button
              variant="primary"
              leftIcon={<PlusIcon size={12} />}
              onClick={() => router.push("/evaluar-candidatos")}
            >
              Iniciar evaluación
            </Button>
          </div>
        </Card>
      </main>
    </div>
  );
}
