"use client";

import React, { useEffect, useRef, useState } from "react";
import { CONSULTOR_ACTIVO } from "@/lib/apiClient";
import type { ConsultorActivo } from "@/types/evaluacion";
import {
  ChevronDownNavIcon,
  LogoCapitalHumano,
  NotificationsIcon,
  PlusIcon,
  UserIcon,
} from "./Icons";
import { Button } from "./Button";
import { FuncionalidadPendienteModal } from "./FuncionalidadPendienteModal";
import { Tooltip } from "./Tooltip";

export type NavSection =
  | "inicio"
  | "puestos"
  | "competencias"
  | "preguntas"
  | "evaluaciones";

export interface NavbarProps {
  activeSection?: NavSection;
  consultor?: ConsultorActivo;
  /**
   * Permite interceptar la navegación (guardián de navegación SPA)
   * cuando hay cambios sin guardar en el flujo.
   */
  onNavigate?: (href: string, label?: string) => void;
}

export function Navbar({
  activeSection = "evaluaciones",
  consultor = CONSULTOR_ACTIVO,
  onNavigate,
}: NavbarProps) {
  const [openMenu, setOpenMenu] = useState<string | null>(null);
  const [funcionalidadPendiente, setFuncionalidadPendiente] = useState<
    string | null
  >(null);
  const headerRef = useRef<HTMLElement | null>(null);

  useEffect(() => {
    if (!openMenu) return;

    const handleClickOutside = (e: MouseEvent) => {
      if (headerRef.current && !headerRef.current.contains(e.target as Node)) {
        setOpenMenu(null);
      }
    };
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOpenMenu(null);
    };

    document.addEventListener("mousedown", handleClickOutside);
    window.addEventListener("keydown", handleKeyDown);
    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
      window.removeEventListener("keydown", handleKeyDown);
    };
  }, [openMenu]);

  const handleLinkClick = (
    e: React.MouseEvent,
    href: string,
    label?: string
  ) => {
    e.preventDefault();
    setOpenMenu(null);
    if (onNavigate) {
      onNavigate(href, label);
    } else if (typeof window !== "undefined") {
      window.location.href = href;
    }
  };

  const handleFuncionalidadPendiente = (nombreFuncionalidad: string) => {
    setOpenMenu(null);
    setFuncionalidadPendiente(nombreFuncionalidad);
  };

  const navItemClass = (section: NavSection) =>
    [
      "relative inline-flex items-center gap-1.5 px-4 h-full ui-navbar-link transition-colors cursor-pointer select-none",
      activeSection === section
        ? "bg-[#EFEFF2] text-[var(--brand-primario-fuerte)] font-semibold border-b-[3px] border-[var(--brand-primario-fuerte)]"
        : "text-[var(--texto-primario)] hover:bg-[#F5F5F7] border-b-[3px] border-transparent",
    ].join(" ");

  return (
    <>
      <header
        ref={headerRef}
        className="sticky top-0 z-30 w-full bg-[var(--superficie-primaria)] border-b border-[#C9CBD3] shadow-[0_1px_4px_rgba(37,46,78,0.06)]"
      >
        <div className="mx-auto flex h-[64px] max-w-[1440px] items-stretch px-4 sm:px-6">
          {/* Marca */}
          <div className="flex items-center pr-5 sm:pr-6 border-r border-[#D9D9D9] shrink-0">
            <a
              href="/consultor"
              onClick={(e) => handleLinkClick(e, "/consultor", "Inicio")}
              className="flex items-center gap-2.5 text-[var(--brand-primario-fuerte)] hover:opacity-90 transition-opacity"
            >
              <LogoCapitalHumano size={30} />
              <span className="text-[18px] font-bold tracking-tight text-[var(--brand-primario-fuerte)] whitespace-nowrap">
                Capital Humano
              </span>
            </a>
          </div>

          {/* Links centrales */}
          <nav
            aria-label="Navegación principal"
            className="hidden lg:flex flex-1 items-stretch justify-center gap-1 px-4 border-r border-[#D9D9D9]"
          >
            <button
              type="button"
              onClick={() => handleFuncionalidadPendiente("Puestos")}
              className={navItemClass("puestos")}
            >
              Puestos
            </button>

            <div className="relative flex items-stretch">
              <button
                type="button"
                aria-expanded={openMenu === "competencias"}
                onClick={() =>
                  setOpenMenu(
                    openMenu === "competencias" ? null : "competencias"
                  )
                }
                className={navItemClass("competencias")}
              >
                <span>Competencias</span>
                <ChevronDownNavIcon
                  size={10}
                  className={`text-[var(--brand-primario-fuerte)] transition-transform duration-150 ${
                    openMenu === "competencias" ? "rotate-180" : ""
                  }`}
                />
              </button>
              {openMenu === "competencias" && (
                <div className="absolute left-0 top-full mt-1 w-56 rounded-[8px] border border-[#C9CBD3] bg-white py-1.5 shadow-lg z-40">
                  <button
                    type="button"
                    onClick={() =>
                      handleFuncionalidadPendiente("Gestionar competencias")
                    }
                    className="w-full text-left px-4 py-2 text-[14px] text-[var(--texto-primario)] hover:bg-[var(--superficie-secundaria)] cursor-pointer"
                  >
                    Gestionar competencias
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      handleFuncionalidadPendiente("Gestionar factores")
                    }
                    className="w-full text-left px-4 py-2 text-[14px] text-[var(--texto-primario)] hover:bg-[var(--superficie-secundaria)] cursor-pointer"
                  >
                    Gestionar factores
                  </button>
                </div>
              )}
            </div>

            <a
              href="/preguntas"
              onClick={(e) => handleLinkClick(e, "/preguntas", "Preguntas")}
              className={navItemClass("preguntas")}
            >
              Preguntas
            </a>

            <div className="relative flex items-stretch">
              <button
                type="button"
                aria-expanded={openMenu === "evaluaciones"}
                onClick={() =>
                  setOpenMenu(
                    openMenu === "evaluaciones" ? null : "evaluaciones"
                  )
                }
                className={navItemClass("evaluaciones")}
              >
                <span>Evaluaciones</span>
                <ChevronDownNavIcon
                  size={10}
                  className={`text-[var(--brand-primario-fuerte)] transition-transform duration-150 ${
                    openMenu === "evaluaciones" ? "rotate-180" : ""
                  }`}
                />
              </button>
              {openMenu === "evaluaciones" && (
                <div className="absolute left-0 top-full mt-1 w-60 rounded-[8px] border border-[#C9CBD3] bg-white py-1.5 shadow-lg z-40">
                  <a
                    href="/evaluar-candidatos"
                    onClick={(e) =>
                      handleLinkClick(
                        e,
                        "/evaluar-candidatos",
                        "Nueva evaluación"
                      )
                    }
                    className="block px-4 py-2 text-[14px] font-medium text-[var(--brand-primario-fuerte)] hover:bg-[var(--superficie-secundaria)]"
                  >
                    Nueva evaluación
                  </a>
                  <button
                    type="button"
                    onClick={() =>
                      handleFuncionalidadPendiente("Orden de mérito")
                    }
                    className="w-full text-left px-4 py-2 text-[14px] text-[var(--texto-primario)] hover:bg-[var(--superficie-secundaria)] cursor-pointer"
                  >
                    Orden de mérito
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      handleFuncionalidadPendiente("Reporte comparativo")
                    }
                    className="w-full text-left px-4 py-2 text-[14px] text-[var(--texto-primario)] hover:bg-[var(--superficie-secundaria)] cursor-pointer"
                  >
                    Reporte comparativo
                  </button>
                  <button
                    type="button"
                    onClick={() =>
                      handleFuncionalidadPendiente("Exportar resultados (CSV)")
                    }
                    className="w-full text-left px-4 py-2 text-[14px] text-[var(--texto-primario)] hover:bg-[var(--superficie-secundaria)] cursor-pointer"
                  >
                    Exportar resultados (CSV)
                  </button>
                </div>
              )}
            </div>
          </nav>

          {/* Botón CTA + Evaluar */}
          <div className="flex flex-1 lg:flex-none items-center justify-center px-4 sm:px-6 lg:px-7 shrink-0">
            <Button
              variant="primary"
              leftIcon={<PlusIcon size={12} />}
              onClick={(e) =>
                handleLinkClick(e, "/evaluar-candidatos", "Evaluar candidatos")
              }
              className="h-[40px] px-5 text-[15px]"
            >
              Evaluar
            </Button>
          </div>

          {/* Notificaciones y perfil de Consultor */}
          <div className="flex items-center gap-4 pl-4 sm:pl-5 border-l border-[#D9D9D9] shrink-0">
            <Tooltip content="Sin notificaciones pendientes" position="bottom">
              <button
                type="button"
                aria-label="Notificaciones"
                onClick={() => handleFuncionalidadPendiente("Notificaciones")}
                className="text-[var(--brand-primario-fuerte)] hover:opacity-80 transition-opacity cursor-pointer"
              >
                <NotificationsIcon size={25} />
              </button>
            </Tooltip>

            <div className="relative">
              <button
                type="button"
                aria-expanded={openMenu === "consultor"}
                aria-haspopup="menu"
                onClick={() =>
                  setOpenMenu(openMenu === "consultor" ? null : "consultor")
                }
                className="flex items-center gap-2.5 rounded-[8px] px-2 py-1.5 hover:bg-[#F5F5F7] transition-colors cursor-pointer"
              >
                <UserIcon
                  size={24}
                  className="text-[var(--brand-primario-fuerte)]"
                />
                <div className="hidden sm:flex flex-col text-left leading-tight">
                  <span className="text-[13px] font-bold text-[var(--texto-primario)]">
                    {consultor.nombreCompleto}
                  </span>
                  <span className="text-[11px] text-[var(--texto-secundario)]">
                    {consultor.rol}
                  </span>
                </div>
                <ChevronDownNavIcon
                  size={10}
                  className={`text-[var(--brand-primario-fuerte)] ml-0.5 transition-transform duration-150 ${
                    openMenu === "consultor" ? "rotate-180" : ""
                  }`}
                />
              </button>

              {openMenu === "consultor" && (
                <div
                  role="menu"
                  className="absolute right-0 top-full mt-2 w-60 rounded-[8px] border border-[#C9CBD3] bg-white py-1.5 shadow-lg z-40"
                >
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() =>
                      handleFuncionalidadPendiente("Importar candidatos (CSV)")
                    }
                    className="w-full text-left px-4 py-2 text-[14px] text-[var(--texto-primario)] hover:bg-[var(--superficie-secundaria)] cursor-pointer"
                  >
                    Importar candidatos (CSV)
                  </button>
                  <button
                    type="button"
                    role="menuitem"
                    onClick={() =>
                      handleFuncionalidadPendiente("Configuración del sistema")
                    }
                    className="w-full text-left px-4 py-2 text-[14px] text-[var(--texto-primario)] hover:bg-[var(--superficie-secundaria)] cursor-pointer"
                  >
                    Configuración del sistema
                  </button>
                  <div className="my-1.5 border-t border-[#E4E5EA]" />
                  <button
                    type="button"
                    role="menuitem"
                    onClick={(e) =>
                      handleLinkClick(
                        e,
                        "/?sesionCerrada=consultor",
                        "Cerrar sesión"
                      )
                    }
                    className="w-full text-left px-4 py-2 text-[14px] font-medium text-[var(--estado-error-fuerte)] hover:bg-[#F9EFEF] cursor-pointer"
                  >
                    Cerrar sesión
                  </button>
                </div>
              )}
            </div>
          </div>
        </div>
      </header>

      <FuncionalidadPendienteModal
        open={Boolean(funcionalidadPendiente)}
        funcionalidad={funcionalidadPendiente}
        onClose={() => setFuncionalidadPendiente(null)}
      />
    </>
  );
}
