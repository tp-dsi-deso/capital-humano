"use client";

import React from "react";

export interface BannerErrorLoginProps {
  mensaje: string;
}

/**
 * Cartel de error de autenticación que se desliza desde debajo de la tarjeta
 * de inicio de sesión tanto en el flujo de consultor como en el de candidato.
 */
export function BannerErrorLogin({ mensaje }: BannerErrorLoginProps) {
  return (
    <div className="relative z-10 mt-4 w-full overflow-hidden">
      <div
        role="alert"
        className="animate-login-error-slide w-full rounded-[2px] border-[1.5px] border-[var(--estado-error-fuerte)] bg-[var(--superficie-error-sutil)] px-4 py-3 text-center text-[14px] font-medium text-[var(--estado-error-fuerte)]"
      >
        {mensaje}
      </div>
    </div>
  );
}
