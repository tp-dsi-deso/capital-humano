"use client";

import React from "react";
import { useRouter } from "next/navigation";
import { AwardIcon, Button, Card, Navbar, PlusIcon } from "@/components/ui";

export default function ConsultorHomePage() {
  const router = useRouter();

  return (
    <div className="min-h-screen flex flex-col">
      <Navbar
        activeSection="inicio"
        onNavigate={(href) => router.push(href)}
      />

      <main className="mx-auto w-full max-w-[1360px] flex-1 px-4 sm:px-6 lg:px-8 py-8 flex flex-col gap-6 animate-view-enter">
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

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-5">
          <Card className="bg-white flex flex-col justify-between gap-4">
            <div className="space-y-1.5">
              <h2 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
                Evaluar candidatos
              </h2>
              <p className="cuerpo-pequeno text-[var(--texto-secundario)]">
                Busque candidatos por criterios y estado, seleccione el puesto y
                valide sus competencias y factores para generar cuestionarios
                con claves alfanuméricas de 8 caracteres.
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

          <Card className="bg-white flex flex-col justify-between gap-4">
            <div className="space-y-1.5">
              <h2 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
                Gestor de preguntas
              </h2>
              <p className="cuerpo-pequeno text-[var(--texto-secundario)]">
                Consulte preguntas por competencia, factor, nombre y estado
                (Libres, En curso, Bloqueadas), visualice detalles con
                ponderaciones, cree nuevas preguntas, modifique y elimine
                preguntas disponibles.
              </p>
            </div>
            <div className="flex flex-wrap justify-end gap-2.5">
              <Button
                variant="secondary"
                onClick={() => router.push("/preguntas/alta")}
              >
                Nueva pregunta
              </Button>
              <Button
                variant="primary"
                onClick={() => router.push("/preguntas")}
              >
                Abrir gestor
              </Button>
            </div>
          </Card>

          <Card className="bg-white flex flex-col justify-between gap-4">
            <div className="space-y-1.5">
              <h2 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
                Orden de mérito
              </h2>
              <p className="cuerpo-pequeno text-[var(--texto-secundario)]">
                Filtre puestos con o sin evaluaciones, consolide una o varias
                evaluaciones para clasificar candidatos aptos y no aptos,
                inspeccione desgloses y exporte en PDF o Excel.
              </p>
            </div>
            <div className="flex justify-end">
              <Button
                variant="primary"
                leftIcon={<AwardIcon size={16} />}
                onClick={() => router.push("/orden-merito")}
              >
                Emitir orden de mérito
              </Button>
            </div>
          </Card>
        </div>
      </main>
    </div>
  );
}
