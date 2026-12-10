"use client";

import React from "react";

/**
 * Sección reservada para el panel de estado de factores del menú del consultor.
 * Mantiene la estructura visual del mockup hasta incorporar sus métricas reales.
 */
export function SectorEstadoFactores() {
  return (
    <section
      aria-labelledby="titulo-estado-factores"
      className="rounded-[4px] border border-[var(--borde-medio)] bg-[var(--superficie-primaria)] overflow-hidden shadow-[var(--sombra-campo)]"
    >
      <div className="min-h-[240px] px-7 sm:px-10 py-8 sm:py-10 flex flex-col md:flex-row md:items-center justify-between gap-8">
        <h2
          id="titulo-estado-factores"
          className="text-[42px] sm:text-[50px] font-bold leading-[1.15] tracking-tight text-[var(--brand-primario-fuerte)] shrink-0"
        >
          <span className="block">Estado</span>
          <span className="block">de</span>
          <span className="block">factores</span>
        </h2>

        <div className="flex-1 flex flex-col items-start md:items-center justify-center text-left md:text-center">
          <span className="inline-flex items-center rounded-full border border-[var(--borde-suave)] bg-[var(--superficie-marca-sutil)] px-4 py-1.5 text-[13px] font-medium text-[var(--texto-secundario)]">
            Próximamente disponible
          </span>
          <p className="mt-2.5 max-w-[420px] text-[13.5px] leading-relaxed text-[var(--texto-secundario)]">
            Aquí se mostrará el estado general de los factores y su cobertura de
            preguntas activas.
          </p>
        </div>
      </div>

      {/* Barra inferior de cierre institucional */}
      <div
        className="h-10 w-full bg-[var(--brand-primario-fuerte)]"
        aria-hidden="true"
      />
    </section>
  );
}
