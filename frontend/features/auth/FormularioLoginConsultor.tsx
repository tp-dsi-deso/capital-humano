"use client";

import React, { useState } from "react";
import {
  Button,
  EyeIcon,
  EyeOffIcon,
  FormField,
  SpinnerStatusIcon,
  TextInput,
} from "@/components/ui";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import type { LoginConsultorRequestDTO } from "@/types/auth";

export interface FormularioLoginConsultorProps {
  cargando: boolean;
  onLimpiarError: () => void;
  onEnviar: (credenciales: LoginConsultorRequestDTO) => Promise<void> | void;
}

interface ErroresConsultor {
  usuario?: string;
  password?: string;
}

/**
 * Tarjeta de inicio de sesión para consultores.
 * Normaliza el usuario LDAP a mayúsculas al escribir y mantiene la contraseña
 * sensible a mayúsculas/minúsculas con alternador de visibilidad.
 */
export function FormularioLoginConsultor({
  cargando,
  onLimpiarError,
  onEnviar,
}: FormularioLoginConsultorProps) {
  const [usuario, setUsuario] = useState("");
  const [password, setPassword] = useState("");
  const [mostrarPassword, setMostrarPassword] = useState(false);
  const [errores, setErrores] = useState<ErroresConsultor>({});

  const manejarSubmit = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const usuarioLimpio = usuario.trim().toUpperCase();
    const nuevosErrores: ErroresConsultor = {};

    if (!usuarioLimpio) {
      nuevosErrores.usuario = "El usuario es obligatorio.";
    }
    if (!password) {
      nuevosErrores.password = "La contraseña es obligatoria.";
    }

    if (Object.keys(nuevosErrores).length > 0) {
      setErrores(nuevosErrores);
      onLimpiarError();
      emitirAlertaSonoraSuave();
      return;
    }

    setErrores({});
    void onEnviar({ usuario: usuarioLimpio, password });
  };

  return (
    <div className="relative z-20 w-full rounded-[4px] bg-[var(--superficie-primaria)] px-8 py-9 shadow-[var(--sombra-modal)] sm:px-10 sm:py-10">
      <div className="mb-7 text-center">
        <h1 className="text-[32px] font-bold leading-tight text-[var(--brand-primario-fuerte)]">
          Consultor
        </h1>
        <p className="mt-1 text-[14.5px] text-[var(--texto-secundario)]">
          Administre puestos, preguntas y reportes
        </p>
      </div>

      <form onSubmit={manejarSubmit} noValidate className="flex flex-col gap-5">
        <FormField
          label="Ingrese su usuario"
          htmlFor="login-consultor-usuario"
          error={errores.usuario}
        >
          <TextInput
            id="login-consultor-usuario"
            name="usuario"
            type="text"
            autoComplete="username"
            maxLength={15}
            value={usuario}
            hasError={Boolean(errores.usuario)}
            disabled={cargando}
            placeholder="Ej: JPEREZ"
            onChange={(e) => {
              setUsuario(e.target.value.toUpperCase());
              if (errores.usuario) {
                setErrores((prev) => ({ ...prev, usuario: undefined }));
              }
              onLimpiarError();
            }}
          />
        </FormField>

        <FormField
          label="Ingrese su contraseña"
          htmlFor="login-consultor-password"
          error={errores.password}
        >
          <div className="relative">
            <TextInput
              id="login-consultor-password"
              name="password"
              type={mostrarPassword ? "text" : "password"}
              autoComplete="current-password"
              maxLength={20}
              value={password}
              hasError={Boolean(errores.password)}
              disabled={cargando}
              placeholder="Ingrese su contraseña"
              className="pr-10"
              onChange={(e) => {
                setPassword(e.target.value);
                if (errores.password) {
                  setErrores((prev) => ({ ...prev, password: undefined }));
                }
                onLimpiarError();
              }}
            />
            <button
              type="button"
              disabled={cargando}
              onClick={() => setMostrarPassword((prev) => !prev)}
              aria-label={
                mostrarPassword ? "Ocultar contraseña" : "Mostrar contraseña"
              }
              className="absolute right-2.5 top-1/2 -translate-y-1/2 rounded-[4px] p-1 text-[var(--texto-secundario)] transition-colors hover:bg-[var(--superficie-sutil)] hover:text-[var(--brand-primario-fuerte)] disabled:cursor-not-allowed disabled:opacity-50 cursor-pointer"
            >
              {mostrarPassword ? <EyeOffIcon size={18} /> : <EyeIcon size={18} />}
            </button>
          </div>
        </FormField>

        <Button
          type="submit"
          variant="primary"
          disabled={cargando}
          leftIcon={
            cargando ? (
              <SpinnerStatusIcon size={16} className="animate-spin" />
            ) : undefined
          }
          className="mt-2 w-full py-3"
        >
          {cargando ? "Iniciando sesión..." : "Iniciar sesión"}
        </Button>
      </form>
    </div>
  );
}
