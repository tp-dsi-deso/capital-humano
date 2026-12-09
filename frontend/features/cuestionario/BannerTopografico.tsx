"use client";

import React from "react";

export type BannerTheme = "neutral" | "success" | "error";

export interface BannerTopograficoProps {
  theme: BannerTheme;
  title: string;
  subtitle: React.ReactNode;
  showAnimatedCheck?: boolean;
}

const THEME_STYLES: Record<
  BannerTheme,
  { border: string; stroke: string; strokeOpacity: number }
> = {
  neutral: {
    border: "border-[var(--banner-borde-neutro)]",
    stroke: "var(--brand-primario-medio)",
    strokeOpacity: 0.5,
  },
  success: {
    border: "border-[var(--banner-borde-exito)]",
    stroke: "var(--estado-exito-fuerte)",
    strokeOpacity: 0.72,
  },
  error: {
    border: "border-[var(--banner-borde-error)]",
    stroke: "var(--estado-error-fuerte)",
    strokeOpacity: 0.72,
  },
};

function ContourWavesSvg({
  stroke,
  opacity,
  side,
}: {
  stroke: string;
  opacity: number;
  side: "left" | "right";
}) {
  return (
    <svg
      viewBox="0 0 220 140"
      fill="none"
      aria-hidden="true"
      preserveAspectRatio="none"
      className={`pointer-events-none select-none absolute top-0 h-full w-[170px] sm:w-[220px] ${
        side === "left" ? "left-0" : "right-0 -scale-x-100 -scale-y-100"
      }`}
    >
      <path
        d="M-15 110 C 20 85, 55 95, 78 145"
        stroke={stroke}
        strokeOpacity={opacity}
        strokeWidth="1.5"
      />
      <path
        d="M-15 80 C 30 52, 80 72, 108 145"
        stroke={stroke}
        strokeOpacity={opacity}
        strokeWidth="1.5"
      />
      <path
        d="M-15 50 C 42 20, 104 48, 138 145"
        stroke={stroke}
        strokeOpacity={opacity}
        strokeWidth="1.5"
      />
      <path
        d="M-15 20 C 56 -10, 128 24, 168 145"
        stroke={stroke}
        strokeOpacity={opacity}
        strokeWidth="1.5"
      />
      <path
        d="M12 -10 C 82 -14, 152 14, 198 145"
        stroke={stroke}
        strokeOpacity={opacity * 0.85}
        strokeWidth="1.5"
      />
      <path
        d="M52 -10 C 114 -4, 174 22, 218 145"
        stroke={stroke}
        strokeOpacity={opacity * 0.65}
        strokeWidth="1.5"
      />
    </svg>
  );
}

/**
 * Encabezado superior con curvas topográficas laterales utilizado en las pantallas
 * de bienvenida, reanudación y cierre del cuestionario.
 */
export function BannerTopografico({
  theme,
  title,
  subtitle,
  showAnimatedCheck = false,
}: BannerTopograficoProps) {
  const styles = THEME_STYLES[theme];

  return (
    <section
      className={`relative overflow-hidden rounded-[6px] border ${styles.border} bg-white px-6 sm:px-14 py-7 text-center shadow-[var(--sombra-tarjeta)]`}
    >
      <ContourWavesSvg
        stroke={styles.stroke}
        opacity={styles.strokeOpacity}
        side="left"
      />
      <ContourWavesSvg
        stroke={styles.stroke}
        opacity={styles.strokeOpacity}
        side="right"
      />

      <div className="relative z-10 mx-auto max-w-[680px] flex flex-col items-center gap-2">
        {showAnimatedCheck && (
          <div
            className="mb-1 inline-flex h-11 w-11 items-center justify-center rounded-full border-2 border-[var(--estado-exito-fuerte)] bg-[var(--superficie-exito-sutil)] animate-badge-pop"
            aria-hidden="true"
          >
            <svg width="22" height="22" viewBox="0 0 24 24" fill="none">
              <path
                d="M5 12.5L9.8 17.3L19 7.5"
                stroke="var(--estado-exito-fuerte)"
                strokeWidth="2.6"
                strokeLinecap="round"
                strokeLinejoin="round"
                className="animate-check-draw"
              />
            </svg>
          </div>
        )}

        <h1 className="text-[22px] sm:text-[26px] font-bold leading-snug text-[var(--texto-primario)]">
          {title}
        </h1>
        <p className="text-[14px] sm:text-[15px] leading-relaxed text-[var(--texto-primario)]/90">
          {subtitle}
        </p>
      </div>
    </section>
  );
}
