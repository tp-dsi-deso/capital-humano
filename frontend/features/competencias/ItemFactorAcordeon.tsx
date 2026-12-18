"use client";

import React, { useState } from "react";
import {
  ChevronDownSmallIcon,
  DragGripIcon,
  FormField,
  TextareaInput,
  TextInput,
  Tooltip,
  TrashIcon,
} from "@/components/ui";
import {
  MAX_DESCRIPCION_FACTOR,
  MAX_NOMBRE_FACTOR,
  type FactorFormRow,
  type FactorRowError,
} from "./competenciaFormHelpers";

export interface ItemFactorAcordeonProps {
  factor: FactorFormRow;
  index: number;
  total: number;
  expanded: boolean;
  error?: FactorRowError;
  isDuplicate: boolean;
  isDragging: boolean;
  isDragOver: boolean;
  disabled?: boolean;
  onToggle: () => void;
  onChange: (campo: "nombre" | "descripcion", valor: string) => void;
  onMoveUp: () => void;
  onMoveDown: () => void;
  onDelete: () => void;
  onDragStart: () => void;
  onDragOver: (e: React.DragEvent) => void;
  onDragLeave: () => void;
  onDrop: () => void;
  onDragEnd: () => void;
}

const claseOrden = (bloqueado: boolean) =>
  `inline-flex h-7 w-7 items-center justify-center rounded-md transition-colors ${
    bloqueado
      ? "text-[var(--texto-secundario)]/35 cursor-not-allowed"
      : "text-[var(--texto-secundario)] hover:bg-[var(--superficie-secundaria)] hover:text-[var(--brand-primario-fuerte)] cursor-pointer"
  }`;

/**
 * Fila compacta tipo acordeón para un factor de competencia (CU 17).
 * Mantiene el nombre editable a la vista y despliega la descripción a demanda.
 */
export function ItemFactorAcordeon({
  factor,
  index,
  total,
  expanded,
  error,
  isDuplicate,
  isDragging,
  isDragOver,
  disabled = false,
  onToggle,
  onChange,
  onMoveUp,
  onMoveDown,
  onDelete,
  onDragStart,
  onDragOver,
  onDragLeave,
  onDrop,
  onDragEnd,
}: ItemFactorAcordeonProps) {
  const [arrastreActivo, setArrastreActivo] = useState(false);
  const errorNombre = isDuplicate
    ? "Nombre de factor repetido."
    : error?.nombre === "Nombre de factor repetido."
      ? undefined
      : error?.nombre;
  const tieneError = Boolean(errorNombre || error?.descripcion);
  const subirBloqueado = disabled || index === 0;
  const bajarBloqueado = disabled || index === total - 1;
  const colorPunto = error?.descripcion
    ? "bg-[var(--estado-error-fuerte)]"
    : factor.descripcion.trim()
      ? "bg-[var(--estado-exito-fuerte)]"
      : "bg-[var(--estado-advertencia-medio)]";

  return (
    <div
      draggable={!disabled && arrastreActivo}
      onMouseUp={() => setArrastreActivo(false)}
      onDragStart={onDragStart}
      onDragOver={onDragOver}
      onDragLeave={onDragLeave}
      onDrop={onDrop}
      onDragEnd={() => {
        setArrastreActivo(false);
        onDragEnd();
      }}
      className={[
        "rounded-[8px] border bg-[var(--superficie-primaria)] transition-all",
        tieneError
          ? "border-[var(--estado-error-fuerte)]"
          : expanded
            ? "border-[var(--brand-primario-fuerte)]/60 shadow-[var(--sombra-campo)]"
            : "border-[var(--borde-suave)]",
        isDragging ? "opacity-50" : "",
        isDragOver ? "ring-2 ring-[var(--brand-primario-fuerte)]" : "",
      ].join(" ")}
    >
      <div onClick={onToggle} className="flex items-center gap-2 px-2.5 py-2 cursor-pointer">
        <Tooltip content="Arrastrar para reordenar" enabled={!disabled}>
          <button
            type="button"
            disabled={disabled}
            onClick={(e) => e.stopPropagation()}
            onMouseDown={() => setArrastreActivo(true)}
            onBlur={() => setArrastreActivo(false)}
            aria-label={`Arrastrar factor ${index + 1}`}
            className={`inline-flex h-8 w-6 items-center justify-center shrink-0 transition-colors ${
              disabled
                ? "text-[var(--texto-secundario)]/40 cursor-not-allowed"
                : "text-[var(--texto-primario)]/70 hover:text-[var(--brand-primario-fuerte)] cursor-grab active:cursor-grabbing"
            }`}
          >
            <DragGripIcon size={15} />
          </button>
        </Tooltip>

        <span className="inline-flex h-6 min-w-[28px] shrink-0 items-center justify-center rounded-full bg-[var(--superficie-marca-sutil)] px-1.5 text-[12px] font-bold tabular-nums text-[var(--brand-primario-fuerte)] select-none">
          #{index + 1}
        </span>

        <TextInput
          aria-label={`Nombre del factor ${index + 1}`}
          maxLength={MAX_NOMBRE_FACTOR}
          placeholder="Nombre del factor *"
          value={factor.nombre}
          disabled={disabled}
          hasError={Boolean(errorNombre)}
          onClick={(e) => e.stopPropagation()}
          onChange={(e) => onChange("nombre", e.target.value)}
          className="flex-1 min-w-0 py-1.5 text-[14px]"
        />

        <div className="flex items-center gap-1 shrink-0" onClick={(e) => e.stopPropagation()}>
          <Tooltip content="Subir orden" enabled={!subirBloqueado}>
            <button type="button" disabled={subirBloqueado} onClick={onMoveUp} aria-label={`Subir factor ${index + 1}`} className={claseOrden(subirBloqueado)}>
              <ChevronDownSmallIcon size={10} className="rotate-180" />
            </button>
          </Tooltip>
          <Tooltip content="Bajar orden" enabled={!bajarBloqueado}>
            <button type="button" disabled={bajarBloqueado} onClick={onMoveDown} aria-label={`Bajar factor ${index + 1}`} className={claseOrden(bajarBloqueado)}>
              <ChevronDownSmallIcon size={10} />
            </button>
          </Tooltip>
          <Tooltip content={expanded ? "Ocultar descripción" : "Editar descripción"}>
            <button type="button" aria-expanded={expanded} aria-label={`${expanded ? "Ocultar" : "Editar"} descripción del factor ${index + 1}`} onClick={onToggle} className="inline-flex h-8 items-center gap-1.5 rounded-md border border-[var(--borde-suave)] bg-[var(--superficie-secundaria)] px-2 text-[12px] font-medium text-[var(--texto-primario)] hover:border-[var(--brand-primario-medio)] transition-colors cursor-pointer">
              <span className={`h-2 w-2 rounded-full ${colorPunto}`} />
              <span className="hidden sm:inline">Descripción</span>
              <ChevronDownSmallIcon size={9} className={`transition-transform duration-150 ${expanded ? "rotate-180" : ""}`} />
            </button>
          </Tooltip>
          <Tooltip content="Eliminar factor" enabled={!disabled}>
            <button type="button" disabled={disabled} onClick={onDelete} aria-label={`Eliminar factor ${index + 1}`} className={`inline-flex h-8 w-8 items-center justify-center rounded-md transition-colors ${disabled ? "text-[var(--estado-error-disabled)] cursor-not-allowed" : "text-[var(--estado-error-fuerte)] hover:bg-[var(--estado-error-fuerte)]/10 cursor-pointer"}`}>
              <TrashIcon size={18} />
            </button>
          </Tooltip>
        </div>
      </div>

      {(errorNombre || (!expanded && error?.descripcion)) && (
        <div role="alert" className="px-3 pb-2 text-[12px] text-[var(--estado-error-fuerte)] leading-snug flex flex-col gap-0.5">
          {errorNombre && <span>{errorNombre}</span>}
          {!expanded && error?.descripcion && <span>{error.descripcion}</span>}
        </div>
      )}

      {expanded && (
        <div className="border-t border-[var(--borde-suave)] bg-[var(--superficie-secundaria)]/55 px-3 py-3 rounded-b-[8px]">
          <FormField label="Descripción" htmlFor={`factor-desc-${factor.uid}`} required error={error?.descripcion}>
            <TextareaInput id={`factor-desc-${factor.uid}`} rows={3} maxLength={MAX_DESCRIPCION_FACTOR} placeholder="Describa qué aspecto evalúa este factor..." value={factor.descripcion} disabled={disabled} hasError={Boolean(error?.descripcion)} onChange={(e) => onChange("descripcion", e.target.value)} className="text-[14px]" />
          </FormField>
        </div>
      )}
    </div>
  );
}
