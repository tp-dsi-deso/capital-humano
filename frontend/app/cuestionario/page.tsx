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

const EJEMPLOS_SEED = [
  { id: 1, etiqueta: "Cuestionario #1", detalle: "Completo (01.4)" },
  { id: 2, etiqueta: "Cuestionario #2", detalle: "Tiempo agotado (01.3)" },
  { id: 3, etiqueta: "Cuestionario #3", detalle: "Sin contestar (vencido)" },
  { id: 4, etiqueta: "Cuestionario #4", detalle: "Activo vigente (01)" },
  { id: 5, etiqueta: "Cuestionario #5", detalle: "En proceso (01.2)" },
  { id: 6, etiqueta: "Cuestionario #6", detalle: "Sin accesos (01.5)" },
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
      setError("Ingrese un número de cuestionario válido (entero positivo).");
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

        <section className="rounded-[8px] border border-[#7C8296] bg-white shadow-[0_4px_12px_rgba(37,46,78,0.10)] overflow-hidden">
          <div className="p-6 flex flex-col gap-5">
            <div className="space-y-1.5">
              <h1 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
                Portal del Candidato
              </h1>
              <p className="cuerpo-pequeno text-[var(--texto-secundario)] leading-relaxed">
                Ingrese el identificador del cuestionario que desea abrir para
                continuar con la evaluación.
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

            <form onSubmit={ingresar} className="flex flex-col gap-4" noValidate>
              <FormField
                label="ID de cuestionario"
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
                  Abrir cuestionario
                </Button>
              </div>
            </form>

            {/* Accesos rápidos a los cuestionarios precargados del seed */}
            <div className="pt-4 border-t border-[#E4E5EA] space-y-2.5">
              <p className="text-[12.5px] font-semibold uppercase tracking-wide text-[var(--texto-secundario)]">
                Datos precargados para prueba rápida
              </p>
              <div className="grid grid-cols-1 sm:grid-cols-3 gap-2.5">
                {EJEMPLOS_SEED.map((item) => (
                  <button
                    key={item.id}
                    type="button"
                    onClick={() => router.push(`/cuestionario/${item.id}`)}
                    className="rounded-[6px] border border-[#C9CBD3] bg-[#F7F8FA] px-3 py-2.5 text-left hover:border-[var(--brand-primario-fuerte)] hover:bg-[#ECEEF3] transition-colors cursor-pointer"
                  >
                    <p className="text-[13.5px] font-semibold text-[var(--brand-primario-fuerte)]">
                      {item.etiqueta}
                    </p>
                    <p className="text-[12px] text-[var(--texto-secundario)]">
                      {item.detalle}
                    </p>
                  </button>
                ))}
              </div>
              <p className="text-[12px] text-[var(--texto-secundario)]">
                Para probar un cuestionario activo nuevo de punta a punta,
                genere una evaluación desde el perfil Consultor e ingrese el ID
                asignado.
              </p>
            </div>
          </div>
        </section>
      </main>
    </div>
  );
}
