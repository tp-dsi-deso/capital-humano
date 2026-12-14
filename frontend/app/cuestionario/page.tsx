"use client";

import React, { useState } from "react";
import { useRouter } from "next/navigation";
import {
  AlertCircleIcon,
  ArrowBackIcon,
  Button,
  FormField,
  LogoCapitalHumano,
  TextInput,
} from "@/components/ui";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";

const REFERENCIAS_ID_PRUEBA = [
  {
    id: "ID 4",
    descripcion: "Candidato ingresa por primera vez (cuestionario activo vigente).",
  },
  {
    id: "ID 5",
    descripcion:
      "Candidato reanuda un cuestionario en proceso (1 de 3 ingresos utilizados).",
  },
  {
    id: "ID 1",
    descripcion: "Candidato intenta ingresar a un cuestionario ya completado.",
  },
  {
    id: "ID 2 (o ID 7)",
    descripcion:
      "Candidato excedió el tiempo máximo requerido para completar el cuestionario.",
  },
  {
    id: "ID 6 (o ID 11)",
    descripcion:
      "Candidato ingresó más de tres veces (límite máximo de accesos alcanzado).",
  },
  {
    id: "ID 3 (o ID 8)",
    descripcion:
      "Candidato no inició el cuestionario dentro del plazo de activación (sin contestar).",
  },
];

export default function AccesoCandidatoPage() {
  const router = useRouter();
  const [cuestionarioId, setCuestionarioId] = useState("");
  const [error, setError] = useState<string | null>(null);

  const ingresar = (e: React.FormEvent) => {
    e.preventDefault();
    const limpio = cuestionarioId.trim();
    const numero = Number(limpio);
    if (!limpio || !Number.isInteger(numero) || numero <= 0) {
      setError("Ingrese un ID válido (número entero positivo).");
      emitirAlertaSonoraSuave();
      return;
    }
    setError(null);
    router.push(`/cuestionario/${numero}`);
  };

  return (
    <div className="min-h-screen flex flex-col justify-center bg-cuestionario-neutral px-4 sm:px-6 py-10">
      <main className="mx-auto w-full max-w-[600px] flex flex-col gap-5 animate-view-enter">
        <div className="flex items-center justify-between gap-3">
          <div className="flex items-center gap-2.5">
            <LogoCapitalHumano size={34} />
            <span className="text-[22px] font-bold tracking-tight text-[var(--brand-primario-fuerte)]">
              Capital Humano
            </span>
          </div>

          <button
            type="button"
            onClick={() => router.push("/")}
            className="inline-flex items-center gap-2 text-[14px] font-medium text-[var(--brand-primario-fuerte)] hover:underline cursor-pointer"
          >
            <ArrowBackIcon size={15} />
            <span>Cambiar perfil</span>
          </button>
        </div>

        <section className="rounded-[8px] border border-[var(--borde-tarjeta)] bg-white shadow-[var(--sombra-tarjeta)] overflow-hidden">
          <div className="p-6 flex flex-col gap-5">
            <div className="space-y-1.5">
              <h1 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
                Portal del Candidato
              </h1>
              <p className="cuerpo-pequeno text-[var(--texto-secundario)] leading-relaxed">
                Ingrese el ID del cuestionario para acceder a la evaluación.
              </p>
            </div>

            <div className="rounded-[6px] border border-[var(--borde-advertencia)] bg-[var(--superficie-advertencia-sutil)] px-3.5 py-2.5 flex items-start gap-2.5">
              <AlertCircleIcon
                size={18}
                className="text-[var(--estado-advertencia-fuerte)] shrink-0 mt-0.5"
              />
              <p className="text-[13px] leading-relaxed text-[var(--estado-advertencia-fuerte)]">
                Como la autenticación por clave de ingreso aún no está
                implementada, este paso selecciona directamente el cuestionario
                por su ID.
              </p>
            </div>

            <form
              onSubmit={ingresar}
              className="flex flex-col gap-4"
              noValidate
            >
              <FormField
                label="ID"
                htmlFor="input-cuestionario-id"
                error={error || undefined}
              >
                <TextInput
                  id="input-cuestionario-id"
                  type="text"
                  inputMode="numeric"
                  placeholder="Ej: 4"
                  value={cuestionarioId}
                  hasError={Boolean(error)}
                  onChange={(e) => {
                    const soloDigitos = e.target.value.replace(/\D/g, "");
                    setCuestionarioId(soloDigitos);
                    if (error) setError(null);
                  }}
                />
              </FormField>

              <div className="flex justify-end">
                <Button type="submit" variant="primary">
                  Ingresar
                </Button>
              </div>
            </form>

            {/* Referencia de IDs precargados en la base de datos */}
            <div className="pt-4 border-t border-[var(--borde-suave)] space-y-2">
              <p className="text-[12.5px] font-semibold uppercase tracking-wide text-[var(--texto-secundario)]">
                IDs de referencia para pruebas
              </p>
              <ul className="space-y-1.5 text-[13px] leading-relaxed text-[var(--texto-secundario)]">
                {REFERENCIAS_ID_PRUEBA.map((item) => (
                  <li key={item.id}>
                    <strong className="font-semibold text-[var(--brand-primario-fuerte)]">
                      {item.id}:
                    </strong>{" "}
                    {item.descripcion}
                  </li>
                ))}
              </ul>
              <p className="pt-1 text-[12px] text-[var(--texto-secundario)]">
                También puede ingresar el ID de un cuestionario nuevo generado
                desde el perfil Consultor al crear una evaluación.
              </p>
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}
