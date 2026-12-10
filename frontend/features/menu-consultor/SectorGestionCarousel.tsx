"use client";

import React, { useCallback, useEffect, useRef, useState } from "react";
import {
  CrearCompetenciaFactoresIcon,
  CrearEvaluacionIcon,
  CrearPreguntaIcon,
  CrearPuestoIcon,
  EmitirOrdenMeritoIcon,
  GenerarReporteComparativoIcon,
  ImportarCandidatosIcon,
} from "./MenuConsultorIcons";

export interface SectorGestionCarouselProps {
  onNavigate: (href: string) => void;
  onFuncionalidadPendiente: (nombre: string) => void;
}

interface AccesoGestionItem {
  id: string;
  label: string;
  href?: string;
  pendiente?: string;
  icono: React.ReactNode;
}

const ACCESOS_GESTION: AccesoGestionItem[] = [
  {
    id: "crear-pregunta",
    label: "Crear pregunta",
    href: "/preguntas/alta",
    icono: <CrearPreguntaIcon size={56} />,
  },
  {
    id: "crear-competencia-factores",
    label: "Crear competencia y factores",
    pendiente: "Crear competencia y factores",
    icono: <CrearCompetenciaFactoresIcon size={56} />,
  },
  {
    id: "crear-puesto",
    label: "Crear puesto",
    pendiente: "Crear puesto",
    icono: <CrearPuestoIcon size={56} />,
  },
  {
    id: "crear-evaluacion",
    label: "Crear evaluación",
    href: "/evaluar-candidatos",
    icono: <CrearEvaluacionIcon size={56} />,
  },
  {
    id: "emitir-orden-merito",
    label: "Emitir orden de mérito",
    href: "/orden-merito",
    icono: <EmitirOrdenMeritoIcon size={56} />,
  },
  {
    id: "importar-candidatos",
    label: "Importar candidatos",
    pendiente: "Importar candidatos",
    icono: <ImportarCandidatosIcon size={56} />,
  },
  {
    id: "generar-reporte-comparativo",
    label: "Generar reporte comparativo",
    pendiente: "Generar reporte comparativo",
    icono: <GenerarReporteComparativoIcon size={56} />,
  },
];

// Tres copias consecutivas garantizan un bucle infinito continuo hacia ambos lados.
const COPIAS_BUCLE = [0, 1, 2] as const;

const UMBRAL_ARRASTRE_PX = 6;
const VENTANA_MUESTRAS_MS = 110;
const VELOCIDAD_MAX_PX_MS = 7.5;
const VELOCIDAD_MIN_INERCIA = 0.015;
const FRICCION_POR_FRAME = 0.955;
const DESPLAZAMIENTO_FLECHA_PX = 340;
const DURACION_FLECHA_MS = 540;

type ModoAnimacion = "reposo" | "arrastrando" | "inercia" | "flecha";

function easeInOutCubic(t: number): number {
  return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
}

/**
 * Carrusel horizontal infinito arrastrable con seguimiento suavizado, inercia
 * proporcional a la fuerza del impulso y flecha discreta en la esquina inferior derecha.
 */
export function SectorGestionCarousel({
  onNavigate,
  onFuncionalidadPendiente,
}: SectorGestionCarouselProps) {
  const trackRef = useRef<HTMLDivElement | null>(null);
  const grupoCentralRef = useRef<HTMLDivElement | null>(null);
  const [arrastrando, setArrastrando] = useState(false);

  // Estado mutable de física en coma flotante para evitar truncamiento sub-píxel y re-renders por frame.
  const fisicaRef = useRef({
    modo: "reposo" as ModoAnimacion,
    anchoCiclo: 0,
    inicioX: 0,
    scrollInicial: 0,
    scrollActual: 0,
    scrollObjetivo: 0,
    velocidad: 0,
    movioSuficiente: false,
    muestras: [] as Array<{ x: number; t: number }>,
    flechaOrigen: 0,
    flechaDestino: 0,
    flechaInicioMs: 0,
  });

  const suprimirClickRef = useRef(false);
  const rafRef = useRef<number | null>(null);
  const tiempoPrevioRef = useRef(0);

  const detenerAnimacion = useCallback(() => {
    if (rafRef.current !== null) {
      window.cancelAnimationFrame(rafRef.current);
      rafRef.current = null;
    }
  }, []);

  // Reubica silenciosamente todas las referencias en la copia central cuando se cruza un ciclo.
  const normalizarBucle = useCallback(() => {
    const el = trackRef.current;
    const f = fisicaRef.current;
    const ciclo = f.anchoCiclo;
    if (!el || ciclo <= 0) {
      return;
    }

    let ajuste = 0;
    while (f.scrollActual + ajuste < ciclo * 0.5) {
      ajuste += ciclo;
    }
    while (f.scrollActual + ajuste >= ciclo * 1.5) {
      ajuste -= ciclo;
    }

    if (ajuste !== 0) {
      f.scrollActual += ajuste;
      f.scrollObjetivo += ajuste;
      f.scrollInicial += ajuste;
      f.flechaOrigen += ajuste;
      f.flechaDestino += ajuste;
      el.scrollLeft = f.scrollActual;
    }
  }, []);

  const iniciarBucle = useCallback(() => {
    if (rafRef.current !== null) {
      return;
    }

    tiempoPrevioRef.current = performance.now();

    const paso = (ahora: number) => {
      const el = trackRef.current;
      const f = fisicaRef.current;
      if (!el || f.modo === "reposo") {
        rafRef.current = null;
        return;
      }

      const dt = Math.min(Math.max(ahora - tiempoPrevioRef.current, 1), 32);
      tiempoPrevioRef.current = ahora;

      if (f.modo === "arrastrando") {
        // Suaviza el seguimiento al puntero para generar aceleración progresiva al tirar.
        const factor = 1 - Math.pow(0.001, dt / 1000);
        f.scrollActual += (f.scrollObjetivo - f.scrollActual) * factor;
        normalizarBucle();
        el.scrollLeft = f.scrollActual;
        rafRef.current = window.requestAnimationFrame(paso);
        return;
      }

      if (f.modo === "inercia") {
        f.scrollActual += f.velocidad * dt;
        normalizarBucle();
        el.scrollLeft = f.scrollActual;

        f.velocidad *= Math.pow(FRICCION_POR_FRAME, dt / 16);

        if (Math.abs(f.velocidad) < VELOCIDAD_MIN_INERCIA) {
          f.modo = "reposo";
          f.velocidad = 0;
          rafRef.current = null;
          return;
        }

        rafRef.current = window.requestAnimationFrame(paso);
        return;
      }

      if (f.modo === "flecha") {
        const progreso = Math.min(
          1,
          (ahora - f.flechaInicioMs) / DURACION_FLECHA_MS,
        );
        const suavizado = easeInOutCubic(progreso);
        f.scrollActual =
          f.flechaOrigen + (f.flechaDestino - f.flechaOrigen) * suavizado;
        normalizarBucle();
        el.scrollLeft = f.scrollActual;

        if (progreso >= 1) {
          f.modo = "reposo";
          rafRef.current = null;
          return;
        }

        rafRef.current = window.requestAnimationFrame(paso);
      }
    };

    rafRef.current = window.requestAnimationFrame(paso);
  }, [normalizarBucle]);

  useEffect(() => {
    // Mide el ancho exacto de un ciclo y posiciona el scroll en la copia central.
    const inicializarCiclo = (centrar: boolean) => {
      const el = trackRef.current;
      const grupo = grupoCentralRef.current;
      if (!el || !grupo) return;

      const ancho = grupo.offsetWidth;
      if (ancho <= 0) return;

      const f = fisicaRef.current;
      f.anchoCiclo = ancho;

      if (centrar) {
        f.scrollActual = ancho;
        f.scrollObjetivo = ancho;
        f.scrollInicial = ancho;
        el.scrollLeft = ancho;
      } else {
        normalizarBucle();
      }
    };

    inicializarCiclo(true);
    const manejarResize = () => inicializarCiclo(false);
    window.addEventListener("resize", manejarResize);

    const manejarMovimiento = (e: PointerEvent) => {
      const f = fisicaRef.current;
      const el = trackRef.current;
      if (f.modo !== "arrastrando" || !el) {
        return;
      }

      const deltaTotal = e.clientX - f.inicioX;
      if (Math.abs(deltaTotal) > UMBRAL_ARRASTRE_PX) {
        f.movioSuficiente = true;
      }

      if (!f.movioSuficiente) {
        return;
      }

      const ahora = performance.now();
      f.scrollObjetivo = f.scrollInicial - deltaTotal;

      // Conserva una ventana móvil de muestras recientes para medir la fuerza real del impulso.
      f.muestras.push({ x: e.clientX, t: ahora });
      while (
        f.muestras.length > 2 &&
        ahora - f.muestras[0].t > VENTANA_MUESTRAS_MS
      ) {
        f.muestras.shift();
      }
    };

    const finalizarArrastre = () => {
      const f = fisicaRef.current;
      if (f.modo !== "arrastrando") {
        return;
      }

      setArrastrando(false);

      if (!f.movioSuficiente) {
        f.modo = "reposo";
        detenerAnimacion();
        return;
      }

      suprimirClickRef.current = true;
      window.setTimeout(() => {
        suprimirClickRef.current = false;
      }, 0);

      const ahora = performance.now();
      const muestras = f.muestras;
      const ultima = muestras[muestras.length - 1];
      const primera = muestras[0];

      if (
        primera &&
        ultima &&
        ahora - ultima.t < 140 &&
        ultima.t - primera.t >= 8
      ) {
        const vBase = (primera.x - ultima.x) / (ultima.t - primera.t);
        // Amplifica de forma no lineal los impulsos más enérgicos.
        const factorFuerza = 1 + Math.min(1.8, Math.abs(vBase) * 0.75);
        const velocidadFinal = Math.max(
          -VELOCIDAD_MAX_PX_MS,
          Math.min(VELOCIDAD_MAX_PX_MS, vBase * factorFuerza),
        );

        if (Math.abs(velocidadFinal) > 0.05) {
          f.velocidad = velocidadFinal;
          f.modo = "inercia";
          iniciarBucle();
          return;
        }
      }

      // Si se soltó casi quieto, completa el desplazamiento pendiente hacia el objetivo sin salto.
      const diferencia = f.scrollObjetivo - f.scrollActual;
      if (Math.abs(diferencia) > 1) {
        f.velocidad = diferencia / 140;
        f.modo = "inercia";
        iniciarBucle();
      } else {
        f.modo = "reposo";
        detenerAnimacion();
      }
    };

    window.addEventListener("pointermove", manejarMovimiento);
    window.addEventListener("pointerup", finalizarArrastre);
    window.addEventListener("pointercancel", finalizarArrastre);

    return () => {
      window.removeEventListener("resize", manejarResize);
      window.removeEventListener("pointermove", manejarMovimiento);
      window.removeEventListener("pointerup", finalizarArrastre);
      window.removeEventListener("pointercancel", finalizarArrastre);
      detenerAnimacion();
    };
  }, [detenerAnimacion, iniciarBucle, normalizarBucle]);

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    // En pantallas táctiles delega el deslizamiento e inercia nativos del navegador.
    if (e.pointerType === "touch" || e.button !== 0) {
      return;
    }

    const el = trackRef.current;
    if (!el) {
      return;
    }

    const ahora = performance.now();
    const f = fisicaRef.current;
    f.modo = "arrastrando";
    f.inicioX = e.clientX;
    f.scrollInicial = el.scrollLeft;
    f.scrollActual = el.scrollLeft;
    f.scrollObjetivo = el.scrollLeft;
    f.velocidad = 0;
    f.movioSuficiente = false;
    f.muestras = [{ x: e.clientX, t: ahora }];

    setArrastrando(true);
    iniciarBucle();
  };

  const handleDeslizarDerecha = () => {
    const el = trackRef.current;
    if (!el) return;

    const f = fisicaRef.current;
    const origen = el.scrollLeft;
    f.modo = "flecha";
    f.scrollActual = origen;
    f.flechaOrigen = origen;
    f.flechaDestino = origen + DESPLAZAMIENTO_FLECHA_PX;
    f.flechaInicioMs = performance.now();
    iniciarBucle();
  };

  const handleClickAcceso = (item: AccesoGestionItem) => {
    if (suprimirClickRef.current) {
      return;
    }
    if (item.href) {
      onNavigate(item.href);
    } else if (item.pendiente) {
      onFuncionalidadPendiente(item.pendiente);
    }
  };

  return (
    <section
      aria-labelledby="titulo-sector-gestion"
      className="rounded-[4px] border border-[var(--borde-medio)] bg-[var(--superficie-primaria)] overflow-hidden shadow-[var(--sombra-campo)]"
    >
      <div className="bg-[var(--brand-primario-fuerte)] px-5 sm:px-6 py-2.5">
        <h2
          id="titulo-sector-gestion"
          className="text-[20px] font-semibold text-white"
        >
          Gestión
        </h2>
      </div>

      <div className="relative">
        <div
          ref={trackRef}
          onPointerDown={handlePointerDown}
          onScroll={() => {
            const f = fisicaRef.current;
            if (f.modo === "reposo" && trackRef.current) {
              f.scrollActual = trackRef.current.scrollLeft;
              normalizarBucle();
            }
          }}
          onClickCapture={(e) => {
            if (suprimirClickRef.current) {
              e.preventDefault();
              e.stopPropagation();
            }
          }}
          role="region"
          aria-label="Accesos rápidos de gestión (carrusel infinito deslizable horizontalmente)"
          className={`overflow-x-auto no-scrollbar select-none pt-7 pb-10 ${
            arrastrando ? "cursor-grabbing" : "cursor-grab"
          }`}
        >
          <div className="flex items-start w-max">
            {COPIAS_BUCLE.map((copia) => {
              const esCopiaCentral = copia === 1;
              return (
                <div
                  key={copia}
                  ref={esCopiaCentral ? grupoCentralRef : undefined}
                  aria-hidden={!esCopiaCentral || undefined}
                  className="flex items-start gap-16 sm:gap-24 pr-16 sm:pr-24 shrink-0"
                >
                  {ACCESOS_GESTION.map((item) => (
                    <button
                      key={`${copia}-${item.id}`}
                      type="button"
                      draggable={false}
                      tabIndex={esCopiaCentral ? 0 : -1}
                      onClick={() => handleClickAcceso(item)}
                      className={`group flex flex-col items-center text-center gap-3 w-[155px] shrink-0 rounded-[8px] px-3 py-2.5 transition-all duration-200 hover:-translate-y-0.5 hover:bg-[var(--superficie-secundaria)] ${
                        arrastrando ? "cursor-grabbing" : "cursor-grab"
                      }`}
                    >
                      <span className="text-[var(--texto-primario)] group-hover:text-[var(--brand-primario-fuerte)] transition-colors duration-150">
                        {item.icono}
                      </span>
                      <span className="text-[15px] font-semibold leading-snug text-[var(--texto-primario)] group-hover:text-[var(--brand-primario-fuerte)] transition-colors duration-150">
                        {item.label}
                      </span>
                    </button>
                  ))}
                </div>
              );
            })}
          </div>
        </div>

        {/* Flecha sutil en la esquina inferior derecha que invita a deslizar */}
        <button
          type="button"
          onClick={handleDeslizarDerecha}
          aria-label="Deslizar accesos hacia la derecha"
          title="Deslizar hacia la derecha"
          className="absolute right-3 bottom-2 inline-flex h-7 w-7 items-center justify-center rounded-full text-[var(--texto-secundario)] opacity-55 transition-all duration-200 cursor-pointer hover:opacity-100 hover:bg-[var(--superficie-secundaria)] hover:text-[var(--brand-primario-fuerte)]"
        >
          <svg
            width="16"
            height="16"
            viewBox="0 0 16 16"
            fill="none"
            xmlns="http://www.w3.org/2000/svg"
            aria-hidden="true"
          >
            <path
              d="M3 8H13M9.5 4.5L13 8L9.5 11.5"
              stroke="currentColor"
              strokeWidth="1.6"
              strokeLinecap="round"
              strokeLinejoin="round"
            />
          </svg>
        </button>
      </div>
    </section>
  );
}
