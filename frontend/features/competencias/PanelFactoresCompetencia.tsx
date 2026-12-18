"use client";

import React, { useState } from "react";
import { Button, Card, PlusIcon } from "@/components/ui";
import { ItemFactorAcordeon } from "./ItemFactorAcordeon";
import type { FactorFormRow, FactorRowError } from "./competenciaFormHelpers";

export interface PanelFactoresCompetenciaProps {
  factores: FactorFormRow[];
  expandedUids: Set<string>;
  rowErrors: Record<string, FactorRowError>;
  duplicateUids: Set<string>;
  disabled?: boolean;
  onAgregar: () => void;
  onToggle: (uid: string) => void;
  onCambiar: (
    uid: string,
    campo: "nombre" | "descripcion",
    valor: string
  ) => void;
  onMover: (desde: number, hacia: number) => void;
  onEliminar: (uid: string) => void;
}

/**
 * Panel derecho del alta de competencia para administrar sus factores asociados
 * mediante un acordeón compacto y reordenable (arrastre y botones subir/bajar).
 */
export function PanelFactoresCompetencia({
  factores,
  expandedUids,
  rowErrors,
  duplicateUids,
  disabled = false,
  onAgregar,
  onToggle,
  onCambiar,
  onMover,
  onEliminar,
}: PanelFactoresCompetenciaProps) {
  const [dragIndex, setDragIndex] = useState<number | null>(null);
  const [dragOverIndex, setDragOverIndex] = useState<number | null>(null);

  const handleDrop = (destino: number) => {
    if (dragIndex !== null && dragIndex !== destino) {
      onMover(dragIndex, destino);
    }
    setDragIndex(null);
    setDragOverIndex(null);
  };

  return (
    <Card className="flex flex-col p-4 min-[1280px]:p-5 min-h-[460px]">
      <h2 className="titulo-h3 text-center text-[var(--texto-primario)] mb-4">
        Factores de la competencia
      </h2>

      {factores.length === 0 ? (
        <div className="flex-1 flex flex-col items-center justify-center rounded-[6px] border border-dashed border-[var(--borde-medio)] bg-[var(--superficie-primaria)]/70 px-6 py-12 text-center">
          <p className="text-[15px] font-semibold text-[var(--texto-primario)]">
            Sin factores asociados
          </p>
          <p className="cuerpo-pequeno text-[var(--texto-secundario)] mt-1.5 max-w-[400px]">
            Agregue los factores que componen esta competencia y haga clic en
            “Descripción” para completar cada uno. También puede guardarla sin
            factores, aunque no podrá evaluarse hasta contar con al menos uno.
          </p>
        </div>
      ) : (
        <div className="flex-1 flex flex-col gap-2.5 overflow-y-auto max-h-[430px] pr-0.5">
          {factores.map((factor, idx) => (
            <ItemFactorAcordeon
              key={factor.uid}
              factor={factor}
              index={idx}
              total={factores.length}
              expanded={expandedUids.has(factor.uid)}
              error={rowErrors[factor.uid]}
              isDuplicate={duplicateUids.has(factor.uid)}
              isDragging={dragIndex === idx}
              isDragOver={dragOverIndex === idx && dragIndex !== idx}
              disabled={disabled}
              onToggle={() => onToggle(factor.uid)}
              onChange={(campo, valor) => onCambiar(factor.uid, campo, valor)}
              onMoveUp={() => onMover(idx, idx - 1)}
              onMoveDown={() => onMover(idx, idx + 1)}
              onDelete={() => onEliminar(factor.uid)}
              onDragStart={() => setDragIndex(idx)}
              onDragOver={(e) => {
                e.preventDefault();
                setDragOverIndex(idx);
              }}
              onDragLeave={() => setDragOverIndex(null)}
              onDrop={() => handleDrop(idx)}
              onDragEnd={() => {
                setDragIndex(null);
                setDragOverIndex(null);
              }}
            />
          ))}
        </div>
      )}

      {duplicateUids.size > 0 && (
        <div
          role="alert"
          className="mt-3 text-right text-[13px] font-medium text-[var(--estado-error-fuerte)]"
        >
          Existen factores con el mismo nombre. Cada factor debe ser único
          dentro de la competencia.
        </div>
      )}

      <div className="mt-4 pt-4 border-t border-[var(--brand-primario-fuerte)]/45 flex flex-wrap items-center justify-between gap-3">
        <Button
          variant="primary"
          leftIcon={<PlusIcon size={12} />}
          disabled={disabled}
          onClick={onAgregar}
        >
          Agregar factor
        </Button>

        <span className="leyenda tabular-nums">
          {factores.length} {factores.length === 1 ? "factor" : "factores"} · El
          orden define la secuencia
        </span>
      </div>
    </Card>
  );
}
