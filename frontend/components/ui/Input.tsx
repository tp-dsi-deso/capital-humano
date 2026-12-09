"use client";

import React from "react";
import { ChevronDownSmallIcon } from "./Icons";

export interface FormFieldProps {
  label: string;
  htmlFor?: string;
  required?: boolean;
  error?: string;
  className?: string;
  children: React.ReactNode;
}

export function FormField({
  label,
  htmlFor,
  required = false,
  error,
  className = "",
  children,
}: FormFieldProps) {
  return (
    <div className={`flex flex-col gap-1.5 ${className}`}>
      <label
        htmlFor={htmlFor}
        className={`text-[15px] font-semibold leading-tight transition-colors ${
          error
            ? "text-[var(--estado-error-fuerte)]"
            : "text-[var(--texto-primario)]"
        }`}
      >
        {label}
        {required && (
          <span
            className="ml-1 text-[var(--estado-error-fuerte)]"
            aria-hidden="true"
          >
            *
          </span>
        )}
      </label>
      {children}
      {error && (
        <span
          role="alert"
          className="leyenda !text-[var(--estado-error-fuerte)] leading-snug"
        >
          {error}
        </span>
      )}
    </div>
  );
}

export interface TextInputProps
  extends React.InputHTMLAttributes<HTMLInputElement> {
  hasError?: boolean;
}

export function TextInput({
  hasError = false,
  className = "",
  ...props
}: TextInputProps) {
  return (
    <input
      aria-invalid={hasError || undefined}
      className={[
        "w-full rounded-[6px] bg-[var(--superficie-primaria)] px-3 py-2 text-[15px] shadow-[var(--sombra-campo)] transition-colors focus:outline-none focus:ring-2",
        hasError
          ? "border-[1.5px] border-[var(--estado-error-fuerte)] text-[var(--estado-error-fuerte)] placeholder:text-[var(--estado-error-fuerte)]/85 focus:ring-[var(--estado-error-fuerte)]/25"
          : "border border-[var(--borde-medio)] text-[var(--texto-primario)] placeholder:text-[var(--texto-secundario)]/75 focus:border-[var(--brand-primario-fuerte)] focus:ring-[var(--brand-primario-fuerte)]/20",
        "disabled:bg-[var(--deshabilitado)] disabled:text-[var(--texto-secundario)] disabled:cursor-not-allowed",
        className,
      ].join(" ")}
      {...props}
    />
  );
}

export interface SelectOption {
  value: string;
  label: string;
}

export interface SelectProps extends Omit<
  React.SelectHTMLAttributes<HTMLSelectElement>,
  "children"
> {
  options: SelectOption[];
  placeholder?: string;
  hasError?: boolean;
  selectRef?: React.Ref<HTMLSelectElement>;
}

export function SelectInput({
  options,
  placeholder,
  hasError = false,
  selectRef,
  className = "",
  value,
  ...props
}: SelectProps) {
  const isPlaceholderSelected = value === "" || value === undefined;

  return (
    <div className={`relative w-full ${className}`}>
      <select
        ref={selectRef}
        value={value}
        aria-invalid={hasError || undefined}
        className={[
          "w-full appearance-none rounded-[6px] bg-[var(--superficie-primaria)] pl-3 pr-9 py-2 text-[15px] shadow-[var(--sombra-campo)] transition-colors focus:outline-none focus:ring-2 cursor-pointer",
          hasError
            ? "border-[1.5px] border-[var(--estado-error-fuerte)] text-[var(--estado-error-fuerte)] focus:ring-[var(--estado-error-fuerte)]/25"
            : [
                "border border-[var(--borde-medio)] focus:border-[var(--brand-primario-fuerte)] focus:ring-[var(--brand-primario-fuerte)]/20",
                isPlaceholderSelected
                  ? "text-[var(--texto-secundario)]"
                  : "text-[var(--texto-primario)]",
              ].join(" "),
          "disabled:bg-[var(--deshabilitado)] disabled:cursor-not-allowed",
        ].join(" ")}
        {...props}
      >
        {placeholder && (
          <option
            value=""
            className={
              hasError
                ? "text-[var(--estado-error-fuerte)]"
                : "text-[var(--texto-secundario)]"
            }
          >
            {placeholder}
          </option>
        )}
        {options.map((opt) => (
          <option
            key={opt.value}
            value={opt.value}
            className="text-[var(--texto-primario)]"
          >
            {opt.label}
          </option>
        ))}
      </select>
      <span
        className={`pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 transition-colors ${
          hasError
            ? "text-[var(--estado-error-fuerte)]"
            : "text-[var(--texto-secundario)]"
        }`}
      >
        <ChevronDownSmallIcon size={11} />
      </span>
    </div>
  );
}

export interface TextareaProps extends React.TextareaHTMLAttributes<HTMLTextAreaElement> {
  hasError?: boolean;
}

export function TextareaInput({
  hasError = false,
  className = "",
  ...props
}: TextareaProps) {
  return (
    <textarea
      aria-invalid={hasError || undefined}
      className={[
        "w-full rounded-[6px] bg-[var(--superficie-primaria)] px-3 py-2 text-[15px] shadow-[var(--sombra-campo)] transition-colors focus:outline-none focus:ring-2 resize-y",
        hasError
          ? "border-[1.5px] border-[var(--estado-error-fuerte)] text-[var(--estado-error-fuerte)] placeholder:text-[var(--estado-error-fuerte)]/85 focus:ring-[var(--estado-error-fuerte)]/25"
          : "border border-[var(--borde-medio)] text-[var(--texto-primario)] placeholder:text-[var(--texto-secundario)]/75 focus:border-[var(--brand-primario-fuerte)] focus:ring-[var(--brand-primario-fuerte)]/20",
        "disabled:bg-[var(--deshabilitado)] disabled:text-[var(--texto-secundario)] disabled:cursor-not-allowed",
        className,
      ].join(" ")}
      {...props}
    />
  );
}
