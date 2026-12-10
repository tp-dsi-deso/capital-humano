"use client";

import React, { useEffect, useRef, useState } from "react";
import { TipMinusIcon, TipPlusIcon } from "./MenuConsultorIcons";

type ClaveEjemplo = "ambiguo" | "preciso";

interface EjemploTip {
  clave: ClaveEjemplo;
  titulo: string;
  contenido: React.ReactNode;
}

const EJEMPLOS_TIP: EjemploTip[] = [
  {
    clave: "ambiguo",
    titulo: "Ambiguo",
    contenido: (
      <>
        <em className="italic">
          “¿Qué arquitectura utiliza IOS para gestionar procesos?”
        </em>{" "}
        <span>(Puede referirse a Apple iOS, Cisco IOS o Nintendo IOS).</span>
      </>
    ),
  },
  {
    clave: "preciso",
    titulo: "Preciso",
    contenido: (
      <em className="italic">
        “¿Qué arquitectura utiliza el sistema operativo móvil iOS (Apple) para
        gestionar procesos en segundo plano?”
      </em>
    ),
  },
];

/**
 * Sección de buenas prácticas de redacción con un signo de interrogación
 * animado progresivamente con el scroll y un acordeón exclusivo de ejemplos.
 */
export function SectorTipRedaccion() {
  const sectionRef = useRef<HTMLElement | null>(null);
  const [progresoScroll, setProgresoScroll] = useState(0);
  const [abierto, setAbierto] = useState<ClaveEjemplo | null>("ambiguo");

  useEffect(() => {
    const reduceMotion = window.matchMedia(
      "(prefers-reduced-motion: reduce)",
    ).matches;
    if (reduceMotion) {
      setProgresoScroll(1);
      return;
    }

    let rafId: number | null = null;

    const calcularProgreso = () => {
      rafId = null;
      const el = sectionRef.current;
      if (!el) {
        return;
      }

      const rect = el.getBoundingClientRect();
      const altoVentana = window.innerHeight;
      const maxScroll = Math.max(
        0,
        document.documentElement.scrollHeight - altoVentana,
      );

      // Posición más alta que la sección alcanza al llegar al final de la página.
      const topAlFinal = rect.top + window.scrollY - maxScroll;
      const inicio = altoVentana * 0.98;
      // Completa el recorrido de forma continua cuando la sección entra plenamente en pantalla.
      const fin = Math.max(altoVentana * 0.36, topAlFinal + 24);
      const recorrido = Math.max(1, inicio - fin);

      const crudo = Math.max(0, Math.min(1, (inicio - rect.top) / recorrido));
      // Curva ease-in-out suave sin saltos bruscos en los extremos.
      const suavizado = crudo * crudo * (3 - 2 * crudo);
      setProgresoScroll(suavizado);
    };

    const programarCalculo = () => {
      if (rafId === null) {
        rafId = window.requestAnimationFrame(calcularProgreso);
      }
    };

    calcularProgreso();
    window.addEventListener("scroll", programarCalculo, { passive: true });
    window.addEventListener("resize", programarCalculo);

    return () => {
      window.removeEventListener("scroll", programarCalculo);
      window.removeEventListener("resize", programarCalculo);
      if (rafId !== null) {
        window.cancelAnimationFrame(rafId);
      }
    };
  }, []);

  // Desplazamiento sutil sin escalado para evitar vibración tipográfica al acercarse a su lugar final.
  const desplazamientoX = Math.round(-22 * (1 - progresoScroll));
  const desplazamientoY = Math.round(-16 * (1 - progresoScroll));
  const opacidad = 0.14 + 0.86 * progresoScroll;
  const porcentajeColor = Math.round(progresoScroll * 100);

  const toggleEjemplo = (clave: ClaveEjemplo) => {
    setAbierto((actual) => (actual === clave ? null : clave));
  };

  return (
    <section
      ref={sectionRef}
      aria-labelledby="titulo-tip-redaccion"
      className="grid grid-cols-1 md:grid-cols-[minmax(180px,28%)_1fr] items-center gap-6 md:gap-10 py-6 sm:py-8"
    >
      {/* Signo de interrogación con entrada sutil y aumento progresivo de intensidad con el scroll */}
      <div
        className="flex items-center justify-center overflow-visible py-2"
        aria-hidden="true"
      >
        <span
          style={{
            transform: `translate3d(${desplazamientoX}px, ${desplazamientoY}px, 0)`,
            opacity: Number(opacidad.toFixed(3)),
            color: `color-mix(in srgb, var(--texto-primario) ${porcentajeColor}%, var(--borde-suave))`,
            transition:
              "transform 160ms ease-out, opacity 160ms ease-out, color 160ms ease-out",
          }}
          className="text-[165px] sm:text-[210px] leading-none font-normal select-none will-change-transform"
        >
          ?
        </span>
      </div>

      {/* Explicación y ejemplos desplegables exclusivos */}
      <div className="flex flex-col">
        <h2
          id="titulo-tip-redaccion"
          className="text-[26px] sm:text-[28px] font-bold text-[var(--texto-primario)]"
        >
          Tip de redacción
        </h2>

        <p className="mt-2 text-[15.5px] text-[var(--texto-primario)]">
          Cuide la puntuación, las mayúsculas y las ambigüedades terminológicas.
        </p>

        <p className="mt-2 text-[13.5px] leading-relaxed text-[var(--texto-secundario)]">
          Una sigla sin contexto o una diferencia entre mayúsculas y minúsculas
          cambia por completo el significado técnico de una consigna. Utilice
          signos de puntuación claros y aclare cuando un término admita más de
          una interpretación.
        </p>

        <div className="mt-5 flex flex-col gap-3">
          {EJEMPLOS_TIP.map((item) => {
            const estaAbierto = abierto === item.clave;
            const panelId = `tip-ejemplo-panel-${item.clave}`;

            return (
              <div
                key={item.clave}
                className="rounded-[4px] border border-[var(--borde-medio)] bg-[var(--superficie-primaria)] shadow-[var(--sombra-tarjeta)] overflow-hidden"
              >
                <button
                  type="button"
                  aria-expanded={estaAbierto}
                  aria-controls={panelId}
                  onClick={() => toggleEjemplo(item.clave)}
                  className="w-full px-4 py-3 text-left flex items-center gap-2.5 cursor-pointer hover:bg-[var(--superficie-secundaria)] transition-colors"
                >
                  <span className="text-[14px] font-bold text-[var(--texto-primario)]">
                    {item.titulo}
                  </span>
                  <span className="inline-flex items-center justify-center text-[var(--texto-primario)]">
                    {estaAbierto ? (
                      <TipMinusIcon size={15} />
                    ) : (
                      <TipPlusIcon size={11} />
                    )}
                  </span>
                </button>

                {/* Transición suave de altura mediante grilla CSS */}
                <div
                  id={panelId}
                  className={`grid transition-[grid-template-rows,opacity] duration-300 ease-out ${
                    estaAbierto
                      ? "grid-rows-[1fr] opacity-100"
                      : "grid-rows-[0fr] opacity-0"
                  }`}
                >
                  <div className="overflow-hidden">
                    <p className="px-4 pb-3.5 text-[13.5px] leading-relaxed text-[var(--texto-primario)]">
                      {item.contenido}
                    </p>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
