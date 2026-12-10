"use client";

import React, { useMemo, useState } from "react";
import {
  AlertCircleIcon,
  Button,
  Card,
  ClearXIcon,
  FeedbackModal,
  FilterChip,
  FormField,
  LockIcon,
  Pagination,
  RefreshButton,
  SearchIcon,
  SortHeader,
  TextInput,
  Tooltip,
} from "@/components/ui";
import { emitirAlertaSonoraSuave } from "@/lib/soundAlert";
import { buscarPuestosOrdenMerito } from "@/services/ordenMeritoService";
import type { SortDirection } from "@/types/common";
import type {
  CriteriosBusquedaPuestoOM,
  FiltroEvaluacionPuesto,
  PuestoOrdenMeritoDTO,
} from "@/types/ordenMerito";

type PuestoSortCol =
  | "codigo"
  | "nombre"
  | "empresa"
  | "cantidadCandidatos"
  | "cantidadEvaluaciones";

export interface PantallaBusquedaPuestoOrdenMeritoProps {
  criterios: CriteriosBusquedaPuestoOM;
  onCriteriosChange: (c: CriteriosBusquedaPuestoOM) => void;
  puestos: PuestoOrdenMeritoDTO[];
  busquedaEjecutada: boolean;
  estadosAplicados: FiltroEvaluacionPuesto[];
  onBusquedaCompletada: (
    lista: PuestoOrdenMeritoDTO[],
    estadosAplicados: FiltroEvaluacionPuesto[],
  ) => void;
  onLimpiarResultados: () => void;
  puestoSeleccionado: PuestoOrdenMeritoDTO | null;
  onSeleccionarPuesto: (puesto: PuestoOrdenMeritoDTO | null) => void;
  cargandoSiguiente: boolean;
  onEmitirOrdenMerito: (puesto: PuestoOrdenMeritoDTO) => void;
  onCancelar: () => void;
}

/**
 * Paso 1 (CU 28): Búsqueda de puestos por código, nombre, empresa y píldoras
 * de estado ("Con evaluaciones" / "Sin evaluaciones"). Sigue exactamente el
 * mismo comportamiento de búsqueda (solo al presionar Buscar) y selección única
 * sin checkboxes que el resto del sistema (CU 20 y CU 25).
 */
export function PantallaBusquedaPuestoOrdenMerito({
  criterios,
  onCriteriosChange,
  puestos,
  busquedaEjecutada,
  estadosAplicados,
  onBusquedaCompletada,
  onLimpiarResultados,
  puestoSeleccionado,
  onSeleccionarPuesto,
  cargandoSiguiente,
  onEmitirOrdenMerito,
  onCancelar,
}: PantallaBusquedaPuestoOrdenMeritoProps) {
  const [buscando, setBuscando] = useState(false);
  const [errorBusqueda, setErrorBusqueda] = useState<string | null>(null);
  const [modalFeedback, setModalFeedback] = useState<{
    open: boolean;
    title: string;
    message: string;
  }>({ open: false, title: "", message: "" });

  const [sortCol, setSortCol] = useState<PuestoSortCol>("codigo");
  const [sortDir, setSortDir] = useState<SortDirection>("asc");
  const [pageSize, setPageSize] = useState<number>(10);
  const [currentPage, setCurrentPage] = useState<number>(1);

  const tieneAlgunCriterio =
    criterios.codigo.trim().length > 0 ||
    criterios.nombre.trim().length > 0 ||
    criterios.empresa.trim().length > 0 ||
    criterios.estadosEvaluacion.length > 0;

  const limpiarHabilitado = busquedaEjecutada || tieneAlgunCriterio;

  const ejecutarBusqueda = async (
    criteriosObjetivo: CriteriosBusquedaPuestoOM = criterios,
  ) => {
    setBuscando(true);
    setErrorBusqueda(null);
    try {
      const lista = await buscarPuestosOrdenMerito({
        codigo: criteriosObjetivo.codigo,
        nombre: criteriosObjetivo.nombre,
        empresa: criteriosObjetivo.empresa,
      });
      const proximosEstados = [...criteriosObjetivo.estadosEvaluacion];
      onBusquedaCompletada(lista, proximosEstados);
      setCurrentPage(1);
      onSeleccionarPuesto(null);
    } catch (err) {
      setErrorBusqueda(
        err instanceof Error
          ? err.message
          : "No se pudo consultar la lista de puestos.",
      );
    } finally {
      setBuscando(false);
    }
  };

  const toggleChipEstado = (estado: FiltroEvaluacionPuesto) => {
    const existe = criterios.estadosEvaluacion.includes(estado);
    const nextEstados = existe
      ? criterios.estadosEvaluacion.filter((e) => e !== estado)
      : [...criterios.estadosEvaluacion, estado];
    onCriteriosChange({ ...criterios, estadosEvaluacion: nextEstados });
  };

  const handleLimpiar = () => {
    onCriteriosChange({
      codigo: "",
      nombre: "",
      empresa: "",
      estadosEvaluacion: [],
    });
    setErrorBusqueda(null);
    setCurrentPage(1);
    onLimpiarResultados();
  };

  const handleSubmitBuscar = (e: React.FormEvent) => {
    e.preventDefault();
    void ejecutarBusqueda(criterios);
  };

  // Filtrado por píldoras aplicadas al presionar Buscar
  const puestosFiltrados = useMemo(() => {
    if (estadosAplicados.length === 0 || estadosAplicados.length === 2) {
      return puestos;
    }
    const soloCon = estadosAplicados.includes("CON_EVALUACIONES");
    return puestos.filter((p) =>
      soloCon ? p.cantidadEvaluaciones > 0 : p.cantidadEvaluaciones === 0,
    );
  }, [puestos, estadosAplicados]);

  const puestosOrdenados = useMemo(() => {
    const list = [...puestosFiltrados];
    list.sort((a, b) => {
      let cmp = 0;
      if (sortCol === "codigo") cmp = a.codigo - b.codigo;
      else if (sortCol === "nombre")
        cmp = a.nombre.localeCompare(b.nombre, "es");
      else if (sortCol === "empresa")
        cmp = a.empresa.localeCompare(b.empresa, "es");
      else if (sortCol === "cantidadCandidatos")
        cmp = a.cantidadCandidatos - b.cantidadCandidatos;
      else cmp = a.cantidadEvaluaciones - b.cantidadEvaluaciones;
      return sortDir === "asc" ? cmp : -cmp;
    });
    return list;
  }, [puestosFiltrados, sortCol, sortDir]);

  const puestosPaginados = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return puestosOrdenados.slice(start, start + pageSize);
  }, [puestosOrdenados, currentPage, pageSize]);

  const handleSort = (col: PuestoSortCol) => {
    if (sortCol === col) {
      setSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setSortCol(col);
      setSortDir("asc");
    }
  };

  // Selección única de fila (sin checkboxes; puestos sin evaluaciones bloqueados como en CU 25/CU 20)
  const handleSelectRow = (puesto: PuestoOrdenMeritoDTO) => {
    if (puesto.cantidadEvaluaciones === 0) {
      onSeleccionarPuesto(null);
      emitirAlertaSonoraSuave();
      setModalFeedback({
        open: true,
        title: "Puesto sin evaluaciones",
        message: `El puesto "${puesto.nombre}" en ${puesto.empresa} no posee evaluaciones por el momento y no puede seleccionarse para emitir el orden de mérito.`,
      });
      return;
    }

    if (puestoSeleccionado?.codigo === puesto.codigo) {
      onSeleccionarPuesto(null);
    } else {
      onSeleccionarPuesto(puesto);
    }
  };

  return (
    <>
      <div className="flex flex-col gap-5">
        {/* Tarjeta 1: Criterios de búsqueda (idéntica a CU 25 y CU 20) */}
        <Card>
          <form onSubmit={handleSubmitBuscar}>
            <div className="flex items-center gap-2.5 mb-4">
              <SearchIcon size={18} className="text-[var(--texto-primario)]" />
              <h2 className="titulo-h3 text-[var(--texto-primario)]">
                Criterios de búsqueda
              </h2>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              <FormField label="Código de puesto" htmlFor="om-filtro-codigo">
                <TextInput
                  id="om-filtro-codigo"
                  type="text"
                  inputMode="numeric"
                  placeholder="Ej: 1..."
                  value={criterios.codigo}
                  onChange={(e) =>
                    onCriteriosChange({
                      ...criterios,
                      codigo: e.target.value.replace(/\D/g, ""),
                    })
                  }
                />
              </FormField>

              <FormField label="Nombre del puesto" htmlFor="om-filtro-nombre">
                <TextInput
                  id="om-filtro-nombre"
                  type="text"
                  placeholder="Todos los puestos"
                  value={criterios.nombre}
                  onChange={(e) =>
                    onCriteriosChange({ ...criterios, nombre: e.target.value })
                  }
                />
              </FormField>

              <FormField label="Empresa" htmlFor="om-filtro-empresa">
                <TextInput
                  id="om-filtro-empresa"
                  type="text"
                  placeholder="Todas las empresas"
                  value={criterios.empresa}
                  onChange={(e) =>
                    onCriteriosChange({
                      ...criterios,
                      empresa: e.target.value,
                    })
                  }
                />
              </FormField>
            </div>

            <div className="mt-4 flex flex-wrap items-end justify-between gap-4">
              <div className="flex flex-col gap-1.5">
                <span className="text-[15px] font-semibold text-[var(--texto-primario)]">
                  Estado
                </span>
                <div className="flex flex-wrap items-center gap-2.5">
                  <Tooltip content="Muestra puestos que poseen evaluaciones creadas">
                    <FilterChip
                      label="Con evaluaciones"
                      selected={criterios.estadosEvaluacion.includes(
                        "CON_EVALUACIONES",
                      )}
                      onToggle={() => toggleChipEstado("CON_EVALUACIONES")}
                    />
                  </Tooltip>
                  <Tooltip content="Muestra puestos que aún no poseen evaluaciones">
                    <FilterChip
                      label="Sin evaluaciones"
                      selected={criterios.estadosEvaluacion.includes(
                        "SIN_EVALUACIONES",
                      )}
                      onToggle={() => toggleChipEstado("SIN_EVALUACIONES")}
                      rightIcon={<LockIcon size={14} />}
                    />
                  </Tooltip>
                </div>
              </div>

              <div className="flex items-center gap-3 ml-auto">
                <Button type="submit" variant="primary" disabled={buscando}>
                  {buscando ? "Buscando..." : "Buscar"}
                </Button>
                <Tooltip content="Borra los criterios y restablece la búsqueda">
                  <Button
                    variant="neutral"
                    disabled={!limpiarHabilitado}
                    onClick={handleLimpiar}
                    leftIcon={<ClearXIcon size={13} />}
                  >
                    Limpiar
                  </Button>
                </Tooltip>
              </div>
            </div>
          </form>
        </Card>

        {/* Tarjeta 2: Resultados de búsqueda */}
        <Card className="flex flex-col flex-1 min-h-[420px]">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <h2 className="titulo-h3 text-[var(--texto-primario)]">
              Resultados de búsqueda
            </h2>

            {busquedaEjecutada && (
              <RefreshButton
                loading={buscando}
                onClick={() => void ejecutarBusqueda(criterios)}
                title="Actualizar lista de puestos"
              />
            )}
          </div>

          {errorBusqueda && (
            <div
              role="alert"
              className="mb-4 rounded-[6px] border border-[var(--estado-error-fuerte)] bg-[var(--superficie-error-sutil)] px-4 py-3 text-[14px] text-[var(--estado-error-fuerte)] flex items-center gap-2.5"
            >
              <AlertCircleIcon size={18} className="shrink-0" />
              <span>{errorBusqueda}</span>
            </div>
          )}

          <div className="overflow-x-auto flex-1 flex flex-col">
            <div className="min-w-[740px] flex-1 flex flex-col">
              <div className="grid grid-cols-[90px_1.5fr_1.3fr_120px_165px_36px] items-center border-b-2 border-[var(--brand-primario-fuerte)] pb-2.5 px-2">
                <div>
                  <SortHeader
                    label="Codigo"
                    active={sortCol === "codigo"}
                    direction={sortDir}
                    onClick={() => handleSort("codigo")}
                  />
                </div>
                <div>
                  <SortHeader
                    label="Nombre del puesto"
                    active={sortCol === "nombre"}
                    direction={sortDir}
                    onClick={() => handleSort("nombre")}
                  />
                </div>
                <div>
                  <SortHeader
                    label="Empresa"
                    active={sortCol === "empresa"}
                    direction={sortDir}
                    onClick={() => handleSort("empresa")}
                  />
                </div>
                <div className="text-center">
                  <SortHeader
                    label="Candidatos"
                    active={sortCol === "cantidadCandidatos"}
                    direction={sortDir}
                    onClick={() => handleSort("cantidadCandidatos")}
                  />
                </div>
                <div className="text-right pr-2">
                  <SortHeader
                    label="Evaluaciones"
                    active={sortCol === "cantidadEvaluaciones"}
                    direction={sortDir}
                    onClick={() => handleSort("cantidadEvaluaciones")}
                  />
                </div>
                <span aria-hidden="true" />
              </div>

              {!busquedaEjecutada ? (
                <div className="flex-1 flex items-center justify-center py-16 px-6 text-center">
                  <p className="cuerpo-pequeno text-[var(--texto-primario)] max-w-[460px]">
                    Llene algún campo para filtrar la búsqueda o solo presione
                    “Buscar” para ver todos los resultados
                  </p>
                </div>
              ) : puestosPaginados.length === 0 ? (
                <div className="flex-1 flex items-center justify-center py-16 px-6 text-center">
                  <p className="cuerpo-pequeno text-[var(--texto-primario)] max-w-[460px]">
                    No se han encontrado resultados con los criterios de
                    búsqueda ingresados
                  </p>
                </div>
              ) : (
                <div className="divide-y divide-[var(--borde-medio)]/70">
                  {puestosPaginados.map((puesto) => {
                    const bloqueado = puesto.cantidadEvaluaciones === 0;
                    const seleccionado =
                      !bloqueado &&
                      puestoSeleccionado?.codigo === puesto.codigo;

                    return (
                      <div
                        key={puesto.codigo}
                        role="row"
                        aria-selected={seleccionado}
                        tabIndex={0}
                        onClick={() => handleSelectRow(puesto)}
                        onDoubleClick={() => {
                          if (bloqueado) {
                            handleSelectRow(puesto);
                            return;
                          }
                          onSeleccionarPuesto(puesto);
                          onEmitirOrdenMerito(puesto);
                        }}
                        onKeyDown={(e) => {
                          if (e.key === "Enter" || e.key === " ") {
                            e.preventDefault();
                            handleSelectRow(puesto);
                          }
                        }}
                        className={[
                          "grid grid-cols-[90px_1.5fr_1.3fr_120px_165px_36px] items-center px-2 py-2.5 text-[14px] transition-colors select-none cursor-pointer",
                          bloqueado
                            ? "bg-[var(--superficie-bloqueada)] text-[var(--texto-secundario)]"
                            : seleccionado
                              ? "bg-white text-[var(--brand-primario-fuerte)] font-bold outline-2 -outline-offset-2 outline-[var(--brand-primario-fuerte)] rounded-[3px] z-10"
                              : "bg-transparent text-[var(--texto-primario)] hover:bg-white/80",
                        ].join(" ")}
                      >
                        <div className="tabular-nums">{puesto.codigo}</div>

                        <div className="truncate pr-3">{puesto.nombre}</div>

                        <div
                          className={`truncate pr-3 ${
                            seleccionado
                              ? "text-[var(--brand-primario-fuerte)]"
                              : "text-[var(--texto-secundario)]"
                          }`}
                        >
                          {puesto.empresa}
                        </div>

                        <div className="text-center tabular-nums">
                          {puesto.cantidadCandidatos}
                        </div>

                        <div className="flex items-center justify-end pr-2">
                          {bloqueado ? (
                            <span className="text-[13px] text-[var(--texto-secundario)]">
                              Sin evaluaciones
                            </span>
                          ) : (
                            <Tooltip
                              content={`${puesto.cantidadEvaluaciones} ${
                                puesto.cantidadEvaluaciones === 1
                                  ? "evaluación generada"
                                  : "evaluaciones generadas"
                              } (${puesto.cantidadEvaluacionesCompletas} ${
                                puesto.cantidadEvaluacionesCompletas === 1
                                  ? "completa"
                                  : "completas"
                              })`}
                            >
                              <span className="inline-flex items-center rounded-full border border-[var(--estado-exito-fuerte)]/35 bg-[var(--superficie-exito-sutil)] px-2.5 py-0.5 text-[12px] font-semibold text-[var(--estado-exito-fuerte)] tabular-nums">
                                {puesto.cantidadEvaluacionesCompletas}/
                                {puesto.cantidadEvaluaciones} completas
                              </span>
                            </Tooltip>
                          )}
                        </div>

                        <div className="flex items-center justify-center">
                          {bloqueado && (
                            <Tooltip content="Puesto sin evaluaciones creadas">
                              <span className="text-[var(--texto-secundario)]">
                                <LockIcon size={16} />
                              </span>
                            </Tooltip>
                          )}
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          </div>

          <div className="mt-auto pt-2 border-t border-[var(--borde-suave)]">
            <Pagination
              pageSize={pageSize}
              onPageSizeChange={(size) => {
                setPageSize(size);
                setCurrentPage(1);
              }}
              totalItems={busquedaEjecutada ? puestosOrdenados.length : 0}
              currentPage={currentPage}
              onPageChange={setCurrentPage}
            />
          </div>
        </Card>

        {/* Barra inferior */}
        <Card className="py-4">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <Button
              variant="danger"
              onClick={onCancelar}
              disabled={cargandoSiguiente}
            >
              Cancelar
            </Button>

            <Tooltip
              content="Primero debe seleccionar un puesto con evaluaciones"
              enabled={!puestoSeleccionado}
            >
              <Button
                variant="primary"
                disabled={!puestoSeleccionado || cargandoSiguiente}
                onClick={() => {
                  if (puestoSeleccionado) {
                    onEmitirOrdenMerito(puestoSeleccionado);
                  }
                }}
              >
                {cargandoSiguiente
                  ? "Consultando evaluaciones..."
                  : "Emitir el orden de mérito"}
              </Button>
            </Tooltip>
          </div>
        </Card>
      </div>

      <FeedbackModal
        open={modalFeedback.open}
        variant="warning"
        title={modalFeedback.title}
        message={modalFeedback.message}
        onClose={() => setModalFeedback((prev) => ({ ...prev, open: false }))}
      />
    </>
  );
}
