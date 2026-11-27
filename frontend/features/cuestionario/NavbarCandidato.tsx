"use client";

import React, { useEffect, useRef, useState } from "react";
import {
  ChevronDownNavIcon,
  LogoCapitalHumano,
  LogOutIcon,
  UserIcon,
} from "@/components/ui";
import type { CuestionarioHeaderInfo } from "@/types/cuestionario";

export interface NavbarCandidatoProps {
  header: CuestionarioHeaderInfo | null;
  onSolicitarCerrarSesion: () => void;
}

/**
 * Barra superior simplificada exclusiva del portal de candidato.
 * No expone navegación del consultor; muestra marca, puesto/empresa evaluados
 * y el menú mínimo del candidato para cerrar sesión.
 */
export function NavbarCandidato({
  header,
  onSolicitarCerrarSesion,
}: NavbarCandidatoProps) {
  const [menuAbierto, setMenuAbierto] = useState(false);
  const headerRef = useRef<HTMLElement | null>(null);

  useEffect(() => {
    if (!menuAbierto) return;
    const handleClickOutside = (e: MouseEvent) => {
      if (headerRef.current && !headerRef.current.contains(e.target as Node)) {
        setMenuAbierto(false);
      }
    };
    const handleEsc = (e: KeyboardEvent) => {
      if (e.key === "Escape") setMenuAbierto(false);
    };
    document.addEventListener("mousedown", handleClickOutside);
    window.addEventListener("keydown", handleEsc);
    return () => {
      document.removeEventListener("mousedown", handleClickOutside);
      window.removeEventListener("keydown", handleEsc);
    };
  }, [menuAbierto]);

  return (
    <header
      ref={headerRef}
      className="sticky top-0 z-30 w-full bg-[var(--superficie-primaria)] border-b border-[#C9CBD3] shadow-[0_1px_4px_rgba(37,46,78,0.06)]"
    >
      <div className="mx-auto flex h-[64px] max-w-[1440px] items-stretch px-4 sm:px-6">
        {/* Marca */}
        <div className="flex items-center pr-4 sm:pr-6 border-r border-[#D9D9D9] shrink-0">
          <div className="flex items-center gap-2.5 select-none">
            <LogoCapitalHumano size={30} />
            <span className="text-[18px] font-bold tracking-tight text-[var(--brand-primario-fuerte)] whitespace-nowrap">
              Capital Humano
            </span>
          </div>
        </div>

        {/* Contexto central: Puesto en Empresa */}
        <div className="flex flex-1 items-center justify-center px-3 sm:px-6 text-center min-w-0">
          {header ? (
            <p className="text-[14px] sm:text-[15px] text-[var(--texto-primario)] truncate">
              <span>Puesto: </span>
              <span className="font-bold text-[var(--brand-primario-fuerte)]">
                {header.puestoNombre}
              </span>
              <span> en </span>
              <span className="font-bold text-[var(--brand-primario-fuerte)]">
                {header.empresaNombre}
              </span>
            </p>
          ) : (
            <span className="text-[14px] text-[var(--texto-secundario)]">
              Portal de evaluación de candidatos
            </span>
          )}
        </div>

        {/* Perfil del candidato + Cerrar sesión */}
        <div className="flex items-center pl-4 sm:pl-5 border-l border-[#D9D9D9] shrink-0">
          <div className="relative">
            <button
              type="button"
              aria-expanded={menuAbierto}
              aria-haspopup="menu"
              onClick={() => setMenuAbierto((prev) => !prev)}
              className="flex items-center gap-2.5 rounded-[8px] px-2 py-1.5 hover:bg-[#F5F5F7] transition-colors cursor-pointer"
            >
              <UserIcon
                size={24}
                className="text-[var(--brand-primario-fuerte)] shrink-0"
              />
              {header && (
                <div className="hidden sm:flex flex-col text-left leading-tight max-w-[190px]">
                  <span className="text-[13px] font-bold text-[var(--texto-primario)] truncate">
                    {header.candidatoNombre}
                  </span>
                  <span className="text-[11px] text-[var(--texto-secundario)] truncate tabular-nums">
                    {header.tipoDocumento}: {header.nroDocumento}
                  </span>
                </div>
              )}
              <ChevronDownNavIcon
                size={10}
                className={`text-[var(--brand-primario-fuerte)] ml-0.5 transition-transform duration-150 ${
                  menuAbierto ? "rotate-180" : ""
                }`}
              />
            </button>

            {menuAbierto && (
              <div
                role="menu"
                className="absolute right-0 top-full mt-2 w-56 rounded-[8px] border border-[#C9CBD3] bg-white py-1.5 shadow-lg z-40"
              >
                {header && (
                  <div className="px-4 py-2 border-b border-[#E4E5EA] sm:hidden">
                    <p className="text-[13px] font-bold text-[var(--texto-primario)] truncate">
                      {header.candidatoNombre}
                    </p>
                    <p className="text-[11px] text-[var(--texto-secundario)] tabular-nums">
                      {header.tipoDocumento}: {header.nroDocumento}
                    </p>
                  </div>
                )}
                <button
                  type="button"
                  role="menuitem"
                  onClick={() => {
                    setMenuAbierto(false);
                    onSolicitarCerrarSesion();
                  }}
                  className="w-full flex items-center gap-2.5 text-left px-4 py-2 text-[14px] font-medium text-[var(--estado-error-fuerte)] hover:bg-[#F9EFEF] transition-colors cursor-pointer"
                >
                  <LogOutIcon size={16} />
                  <span>Cerrar sesión</span>
                </button>
              </div>
            )}
          </div>
        </div>
      </div>
    </header>
  );
}
