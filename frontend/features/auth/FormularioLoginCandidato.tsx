"use client";

import React, { useState } from "react";
import {
  Button,
  EyeIcon,
  EyeOffIcon,
  SelectInput,
  SpinnerStatusIcon,
  TextInput,
  type SelectOption,
} from "@/components/ui";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import type { LoginCandidatoRequestDTO, TipoDocumento } from "@/types/auth";

const OPCIONES_DOCUMENTO: SelectOption[] = [
  { value: "DNI", label: "DNI" },
  { value: "LE", label: "LE" },
  { value: "LC", label: "LC" },
  { value: "PP", label: "PP" },
];
const REGEX_ALFANUMERICO = /^[A-Za-z0-9]+$/;

export interface FormularioLoginCandidatoProps {
  cargando: boolean;
  onLimpiarError: () => void;
  onEnviar: (credenciales: LoginCandidatoRequestDTO) => Promise<void> | void;
}

interface ErroresCandidato {
  nroDocumento?: string;
  clave?: string;
}

/**
 * Tarjeta de inicio de sesión para candidatos (superficie oscura de marca).
 * Admite documentos alfanuméricos (ej. pasaporte `PP`) y clave de 8 caracteres.
 */
export function FormularioLoginCandidato({
  cargando,
  onLimpiarError,
  onEnviar,
}: FormularioLoginCandidatoProps) {
  const [tipoDocumento, setTipoDocumento] = useState<TipoDocumento>("DNI");
  const [nroDocumento, setNroDocumento] = useState("");
  const [clave, setClave] = useState("");
  const [mostrarClave, setMostrarClave] = useState(false);
  const [errores, setErrores] = useState<ErroresCandidato>({});

  const manejarSubmit = (e: React.FormEvent<HTMLFormElement>) => {
    e.preventDefault();
    const docLimpio = nroDocumento.trim();
    const claveLimpia = clave.trim().toUpperCase();
    const nuevos: ErroresCandidato = {};

    if (!docLimpio) {
      nuevos.nroDocumento = "El número de documento es obligatorio.";
    } else if (!REGEX_ALFANUMERICO.test(docLimpio)) {
      nuevos.nroDocumento = "Solo se permiten letras y números.";
    }
    if (!claveLimpia) {
      nuevos.clave = "La clave de acceso es obligatoria.";
    } else if (!REGEX_ALFANUMERICO.test(claveLimpia) || claveLimpia.length !== 8) {
      nuevos.clave = "La clave debe tener 8 caracteres alfanuméricos.";
    }

    if (Object.keys(nuevos).length > 0) {
      setErrores(nuevos);
      onLimpiarError();
      emitirAlertaSonoraSuave();
      return;
    }

    setErrores({});
    void onEnviar({ tipoDocumento, nroDocumento: docLimpio, clave: claveLimpia });
  };

  return (
    <div className="relative z-20 w-full rounded-[4px] bg-[var(--brand-primario-fuerte)] px-8 py-9 shadow-[var(--sombra-modal)] sm:px-10 sm:py-10">
      <div className="mb-7 text-center">
        <h1 className="text-[32px] font-bold leading-tight text-[var(--superficie-primaria)]">
          Candidato
        </h1>
        <p className="mt-1 text-[14.5px] text-[var(--superficie-primaria)]/85">
          Ingrese para realizar el cuestionario asignado.
        </p>
      </div>

      <form onSubmit={manejarSubmit} noValidate className="flex flex-col gap-5">
        <div className="grid grid-cols-[1fr_104px] gap-3 sm:grid-cols-[1fr_116px]">
          <div className="flex flex-col gap-1.5">
            <label htmlFor="login-candidato-doc" className="text-[15px] font-semibold leading-tight text-[var(--superficie-primaria)]">
              Ingrese su documento
            </label>
            <TextInput
              id="login-candidato-doc"
              name="nroDocumento"
              type="text"
              autoComplete="off"
              maxLength={20}
              value={nroDocumento}
              hasError={Boolean(errores.nroDocumento)}
              disabled={cargando}
              placeholder="Ej: 39441208"
              onChange={(e) => {
                setNroDocumento(e.target.value);
                if (errores.nroDocumento) setErrores((p) => ({ ...p, nroDocumento: undefined }));
                onLimpiarError();
              }}
            />
            {errores.nroDocumento && (
              <span role="alert" className="leyenda !text-[var(--superficie-error-sutil)] leading-snug">
                {errores.nroDocumento}
              </span>
            )}
          </div>

          <div className="flex flex-col gap-1.5">
            <label htmlFor="login-candidato-tipo" className="text-[15px] font-semibold leading-tight text-[var(--superficie-primaria)]">
              Tipo
            </label>
            <SelectInput
              id="login-candidato-tipo"
              name="tipoDocumento"
              options={OPCIONES_DOCUMENTO}
              value={tipoDocumento}
              disabled={cargando}
              onChange={(e) => {
                setTipoDocumento(e.target.value as TipoDocumento);
                onLimpiarError();
              }}
            />
          </div>
        </div>

        <div className="flex flex-col gap-1.5">
          <label htmlFor="login-candidato-clave" className="text-[15px] font-semibold leading-tight text-[var(--superficie-primaria)]">
            Ingrese la clave de acceso
          </label>
          <div className="relative">
            <TextInput
              id="login-candidato-clave"
              name="clave"
              type={mostrarClave ? "text" : "password"}
              autoComplete="off"
              maxLength={8}
              value={clave}
              hasError={Boolean(errores.clave)}
              disabled={cargando}
              placeholder="Ej: NP34QR56"
              className="pr-10"
              onChange={(e) => {
                setClave(e.target.value.toUpperCase());
                if (errores.clave) setErrores((p) => ({ ...p, clave: undefined }));
                onLimpiarError();
              }}
            />
            <button
              type="button"
              disabled={cargando}
              onClick={() => setMostrarClave((prev) => !prev)}
              aria-label={mostrarClave ? "Ocultar clave" : "Mostrar clave"}
              className="absolute right-2.5 top-1/2 -translate-y-1/2 cursor-pointer rounded-[4px] p-1 text-[var(--texto-secundario)] transition-colors hover:bg-[var(--superficie-sutil)] hover:text-[var(--brand-primario-fuerte)] disabled:cursor-not-allowed disabled:opacity-50"
            >
              {mostrarClave ? <EyeOffIcon size={18} /> : <EyeIcon size={18} />}
            </button>
          </div>
          {errores.clave && (
            <span role="alert" className="leyenda !text-[var(--superficie-error-sutil)] leading-snug">
              {errores.clave}
            </span>
          )}
        </div>

        <Button
          type="submit"
          variant="secondary"
          disabled={cargando}
          leftIcon={cargando ? <SpinnerStatusIcon size={16} className="animate-spin" /> : undefined}
          className="mt-2 w-full border-transparent py-3"
        >
          {cargando ? "Iniciando sesión..." : "Iniciar sesión"}
        </Button>
      </form>
    </div>
  );
}
