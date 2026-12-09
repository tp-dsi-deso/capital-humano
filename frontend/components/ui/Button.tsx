"use client";

import React from "react";

export type ButtonVariant =
  | "primary"
  | "secondary"
  | "danger"
  | "success"
  | "success-outline"
  | "warning"
  | "warning-outline"
  | "neutral";

export interface ButtonProps
  extends React.ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant;
  leftIcon?: React.ReactNode;
  rightIcon?: React.ReactNode;
  /** Permite aspecto visual deshabilitado pero capturando click si se necesita validación explícita */
  softDisabled?: boolean;
}

const VARIANT_CLASSES: Record<
  ButtonVariant,
  { enabled: string; disabled: string }
> = {
  primary: {
    enabled:
      "bg-[var(--brand-primario-fuerte)] text-white hover:bg-[var(--brand-primario-hover)] active:bg-[var(--brand-primario-activo)] border border-transparent",
    disabled:
      "bg-[var(--brand-primario-disabled)] text-white border border-transparent",
  },
  secondary: {
    enabled:
      "bg-[var(--superficie-primaria)] text-[var(--brand-primario-fuerte)] border-2 border-[var(--brand-primario-fuerte)] hover:bg-[var(--superficie-secundaria)] active:bg-[var(--superficie-sutil)]",
    disabled:
      "bg-[var(--superficie-primaria)] text-[var(--brand-primario-disabled)] border-2 border-[var(--brand-primario-disabled)]",
  },
  danger: {
    enabled:
      "bg-[var(--estado-error-fuerte)] text-white hover:bg-[var(--estado-error-hover)] active:bg-[var(--estado-error-activo)] border border-transparent",
    disabled:
      "bg-[var(--estado-error-disabled)] text-white border border-transparent",
  },
  success: {
    enabled:
      "bg-[var(--estado-exito-fuerte)] text-white hover:bg-[var(--estado-exito-hover)] active:bg-[var(--estado-exito-activo)] border border-transparent",
    disabled:
      "bg-[var(--estado-exito-disabled)] text-white border border-transparent",
  },
  neutral: {
    enabled:
      "bg-[var(--neutro-boton-fondo)] text-[var(--brand-primario-fuerte)] border border-[var(--borde-medio)] hover:bg-[var(--neutro-boton-hover)] active:bg-[var(--neutro-boton-activo)]",
    disabled:
      "bg-[var(--neutro-boton-disabled)] text-[var(--brand-primario-disabled)] border border-[var(--borde-suave)]",
  },
  "success-outline": {
    enabled:
      "bg-[var(--superficie-primaria)] text-[var(--estado-exito-fuerte)] border-2 border-[var(--estado-exito-fuerte)] hover:bg-[var(--superficie-exito-sutil)] active:bg-[var(--superficie-sutil)]",
    disabled:
      "bg-[var(--superficie-primaria)] text-[var(--estado-exito-disabled)] border-2 border-[var(--estado-exito-disabled)]",
  },
  warning: {
    enabled:
      "bg-[var(--estado-advertencia-fuerte)] text-white hover:bg-[var(--estado-advertencia-hover)] active:bg-[var(--estado-advertencia-activo)] border border-transparent",
    disabled:
      "bg-[var(--estado-advertencia-disabled)] text-white border border-transparent",
  },
  "warning-outline": {
    enabled:
      "bg-[var(--superficie-primaria)] text-[var(--estado-advertencia-fuerte)] border-2 border-[var(--estado-advertencia-fuerte)] hover:bg-[var(--superficie-advertencia-sutil)] active:bg-[var(--superficie-sutil)]",
    disabled:
      "bg-[var(--superficie-primaria)] text-[var(--estado-advertencia-disabled)] border-2 border-[var(--estado-advertencia-disabled)]",
  },
};

export function Button({
  variant = "primary",
  leftIcon,
  rightIcon,
  disabled,
  softDisabled = false,
  className = "",
  children,
  type = "button",
  ...props
}: ButtonProps) {
  const isVisuallyDisabled = Boolean(disabled || softDisabled);
  const styles = VARIANT_CLASSES[variant];

  return (
    <button
      type={type}
      disabled={disabled}
      aria-disabled={isVisuallyDisabled || undefined}
      className={[
        "inline-flex items-center justify-center gap-2.5 rounded-[8px] px-5 py-2.5 text-[16px] font-medium leading-none transition-all duration-150 select-none ch-shadow-btn",
        isVisuallyDisabled
          ? `${styles.disabled} ${disabled ? "cursor-not-allowed" : "cursor-pointer"}`
          : `${styles.enabled} cursor-pointer`,
        className,
      ].join(" ")}
      {...props}
    >
      {leftIcon && (
        <span className="inline-flex items-center shrink-0">{leftIcon}</span>
      )}
      <span>{children}</span>
      {rightIcon && (
        <span className="inline-flex items-center shrink-0">{rightIcon}</span>
      )}
    </button>
  );
}
