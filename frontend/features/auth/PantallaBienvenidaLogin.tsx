"use client";

import React from "react";

export interface PantallaBienvenidaLoginProps {
  onContinuar: () => void;
}

/**
 * Cartel inicial de bienvenida superpuesto al fondo geométrico animado.
 * Se omite inmediatamente al hacer clic o presionar Enter/Espacio.
 */
export function PantallaBienvenidaLogin({
  onContinuar,
}: PantallaBienvenidaLoginProps) {
  return (
    <div
      role="button"
      tabIndex={0}
      aria-label="Continuar al selector de perfiles"
      onClick={onContinuar}
      onKeyDown={(e) => {
        if (e.key === "Enter" || e.key === " ") {
          e.preventDefault();
          onContinuar();
        }
      }}
      className="fixed inset-0 z-30 flex cursor-pointer items-center justify-center px-6"
    >
      <div className="animate-login-splash-box rounded-[2px] border-[1.5px] border-[var(--borde-medio)] bg-[var(--superficie-primaria)] px-8 py-6 shadow-[var(--sombra-tarjeta)] sm:px-14 sm:py-9">
        <h1 className="animate-login-splash-text text-center text-[28px] font-bold tracking-tight text-[var(--brand-primario-fuerte)] sm:text-[42px] md:text-[48px]">
          ¡Bienvenido a Capital Humano!
        </h1>
      </div>
    </div>
  );
}
