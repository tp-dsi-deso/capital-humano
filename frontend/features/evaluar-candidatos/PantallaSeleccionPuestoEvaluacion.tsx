"use client";

import React, { useEffect, useMemo, useState } from "react";
import {
  AlertTriangleIcon,
  Button,
  Card,
  ChevronDownSmallIcon,
  ClearXIcon,
  DetailModal,
  FeedbackModal,
  FormField,
  Pagination,
  RefreshButton,
  SelectInput,
  SortArrowsIcon,
  Tooltip,
  TriangleExpandIcon,
} from "@/components/ui";
import {
  buscarPuestos,
  obtenerDetallePuesto,
} from "@/services/evaluacionService";
import type {
  CandidatoBusquedaDTO,
  CompetenciaEvaluacionDTO,
  EstadoCompetenciaEvaluacion,
  PuestoBusquedaDTO,
  PuestoDetalleDTO,
  SortDirection,
} from "@/types/evaluacion";

type CompSortColumn = "competencia" | "ponderacion" | "factores" | "estado";

const PRIORIDAD_ESTADO: Record<EstadoCompetenciaEvaluacion, number> = {
  HABILITADO: 2,
  HABILITADO_PARCIAL: 1,
  INHABILITADO: 0,
};

function obtenerEstadoCompetencia(
  comp: CompetenciaEvaluacionDTO
): EstadoCompetenciaEvaluacion {
  if (!comp.evaluable) {
    return "INHABILITADO";
  }
  const todosEvaluables =
    comp.factores.length > 0 && comp.factores.every((f) => f.evaluable);
  return todosEvaluables ? "HABILITADO" : "HABILITADO_PARCIAL";
}

export interface PantallaSeleccionPuestoProps {
  candidatosAEvaluar: CandidatoBusquedaDTO[];
  selectedEmpresaCodigo: string;
  selectedPuestoNombre: string;
  detallePuesto: PuestoDetalleDTO | null;
  onSelectionStateChange: (state: {
    selectedEmpresaCodigo: string;
    selectedPuestoNombre: string;
    detallePuesto: PuestoDetalleDTO | null;
  }) => void;
  onAtras: () => void;
  onSiguiente: () => void;
}

export function PantallaSeleccionPuestoEvaluacion({
  candidatosAEvaluar,
  selectedEmpresaCodigo,
  selectedPuestoNombre,
  detallePuesto,
  onSelectionStateChange,
  onAtras,
  onSiguiente,
}: PantallaSeleccionPuestoProps) {
  const [catalogoPuestos, setCatalogoPuestos] = useState<PuestoBusquedaDTO[]>(
    []
  );
  const [cargandoDetalle, setCargandoDetalle] = useState(false);
  const [verListaCandidatos, setVerListaCandidatos] = useState(false);
  const [expandedCompIds, setExpandedCompIds] = useState<Set<number>>(
    new Set()
  );

  // Ordenamiento y paginación de competencias
  const [sortCol, setSortCol] = useState<CompSortColumn>("competencia");
  const [sortDir, setSortDir] = useState<SortDirection>("asc");
  const [pageSize, setPageSize] = useState<number>(10);
  const [currentPage, setCurrentPage] = useState<number>(1);

  // Modales informativos / validación
  const [modalNuevaPestania, setModalNuevaPestania] = useState(false);
  const [modalNoEvaluables, setModalNoEvaluables] = useState<string[] | null>(
    null
  );
  const [modalError, setModalError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    buscarPuestos()
      .then((puestos) => {
        if (active) setCatalogoPuestos(puestos);
      })
      .catch((err) => {
        if (active) {
          setModalError(
            err instanceof Error
              ? err.message
              : "No se pudo cargar el catálogo de puestos."
          );
        }
      });
    return () => {
      active = false;
    };
  }, []);

  // Opciones bidireccionales (Camino A y Camino B del diagrama de secuencia)
  const empresasDisponibles = useMemo(() => {
    const filtrados = selectedPuestoNombre
      ? catalogoPuestos.filter((p) => p.nombre === selectedPuestoNombre)
      : catalogoPuestos;

    const map = new Map<number, string>();
    filtrados.forEach((p) => map.set(p.empresa.id, p.empresa.nombre));
    return Array.from(map.entries())
      .map(([id, nombre]) => ({ value: String(id), label: nombre }))
      .sort((a, b) => a.label.localeCompare(b.label, "es"));
  }, [catalogoPuestos, selectedPuestoNombre]);

  const puestosDisponibles = useMemo(() => {
    const filtrados = selectedEmpresaCodigo
      ? catalogoPuestos.filter(
          (p) => String(p.empresa.id) === selectedEmpresaCodigo
        )
      : catalogoPuestos;

    const uniqueNames = Array.from(
      new Set(filtrados.map((p) => p.nombre))
    ).sort((a, b) => a.localeCompare(b, "es"));
    return uniqueNames.map((nombre) => ({ value: nombre, label: nombre }));
  }, [catalogoPuestos, selectedEmpresaCodigo]);

  const requiereDesambiguacionEmpresa =
    Boolean(selectedPuestoNombre) &&
    !selectedEmpresaCodigo &&
    empresasDisponibles.length > 1;

  const cargarDetallePorId = async (
    puestoId: number,
    empresaCod: string,
    puestoNom: string
  ) => {
    setCargandoDetalle(true);
    try {
      const detalle = await obtenerDetallePuesto(puestoId);
      onSelectionStateChange({
        selectedEmpresaCodigo: empresaCod,
        selectedPuestoNombre: puestoNom,
        detallePuesto: detalle,
      });
      setCurrentPage(1);
    } catch (err) {
      setModalError(
        err instanceof Error
          ? err.message
          : "No fue posible obtener las características del puesto."
      );
    } finally {
      setCargandoDetalle(false);
    }
  };

  // Camino A: Seleccionar Empresa
  const handleSelectEmpresa = async (empresaCod: string) => {
    if (!empresaCod) {
      onSelectionStateChange({
        selectedEmpresaCodigo: "",
        selectedPuestoNombre,
        detallePuesto: null,
      });
      return;
    }

    const match = selectedPuestoNombre
      ? catalogoPuestos.find(
          (p) =>
            String(p.empresa.id) === empresaCod &&
            p.nombre === selectedPuestoNombre
        )
      : undefined;

    if (match) {
      await cargarDetallePorId(match.id, empresaCod, match.nombre);
    } else {
      onSelectionStateChange({
        selectedEmpresaCodigo: empresaCod,
        selectedPuestoNombre: "",
        detallePuesto: null,
      });
      setExpandedCompIds(new Set());
    }
  };

  // Camino B: Seleccionar Puesto (con desambiguación por empresa si existe en más de una)
  const handleSelectPuesto = async (puestoNom: string) => {
    if (!puestoNom) {
      onSelectionStateChange({
        selectedEmpresaCodigo,
        selectedPuestoNombre: "",
        detallePuesto: null,
      });
      setExpandedCompIds(new Set());
      return;
    }

    const coincidencias = catalogoPuestos.filter((p) => p.nombre === puestoNom);

    if (selectedEmpresaCodigo) {
      const exacto = coincidencias.find(
        (p) => String(p.empresa.id) === selectedEmpresaCodigo
      );
      if (exacto) {
        await cargarDetallePorId(exacto.id, selectedEmpresaCodigo, puestoNom);
        return;
      }
    }

    if (coincidencias.length === 1) {
      const unico = coincidencias[0];
      await cargarDetallePorId(
        unico.id,
        String(unico.empresa.id),
        unico.nombre
      );
    } else {
      onSelectionStateChange({
        selectedEmpresaCodigo: "",
        selectedPuestoNombre: puestoNom,
        detallePuesto: null,
      });
      setExpandedCompIds(new Set());
    }
  };

  const limpiarFiltros = () => {
    onSelectionStateChange({
      selectedEmpresaCodigo: "",
      selectedPuestoNombre: "",
      detallePuesto: null,
    });
    setExpandedCompIds(new Set());
    setCurrentPage(1);
  };

  const presionarActualizarPuesto = async () => {
    if (!detallePuesto || cargandoDetalle) return;
    await cargarDetallePorId(
      detallePuesto.id,
      String(detallePuesto.empresa.id),
      detallePuesto.nombre
    );
  };

  const toggleExpandCompetencia = (competenciaId: number) => {
    setExpandedCompIds((prev) => {
      const next = new Set(prev);
      if (next.has(competenciaId)) {
        next.delete(competenciaId);
      } else {
        next.add(competenciaId);
      }
      return next;
    });
  };

  const presionarIrAAgregarPregunta = (
    competenciaId: number,
    factorId: number
  ) => {
    const params = new URLSearchParams({
      competenciaId: String(competenciaId),
      factorId: String(factorId),
    });
    window.open(
      `/preguntas/alta?${params.toString()}`,
      "_blank",
      "noopener,noreferrer"
    );
    setModalNuevaPestania(true);
  };

  const presionarSiguiente = () => {
    // Flujo alternativo 10.A
    if (!detallePuesto) {
      setModalError("Debe seleccionar una función o puesto.");
      return;
    }

    // Flujo alternativo 9.A: Alguna competencia no posee al menos un factor activo con >= 2 preguntas
    const competenciasNoEvaluables = detallePuesto.competencias
      .filter((c) => !c.evaluable)
      .map((c) => c.nombre);

    if (competenciasNoEvaluables.length > 0 || !detallePuesto.evaluable) {
      setModalNoEvaluables(competenciasNoEvaluables);
      return;
    }

    onSiguiente();
  };

  const handleSort = (col: CompSortColumn) => {
    if (sortCol === col) {
      setSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setSortCol(col);
      setSortDir("asc");
    }
  };

  const competenciasOrdenadas = useMemo(() => {
    if (!detallePuesto) return [];
    const list: CompetenciaEvaluacionDTO[] = [...detallePuesto.competencias];
    list.sort((a, b) => {
      let cmp = 0;
      if (sortCol === "competencia") {
        cmp = a.nombre.localeCompare(b.nombre, "es");
      } else if (sortCol === "ponderacion") {
        cmp = a.puntajeMinimo - b.puntajeMinimo;
      } else if (sortCol === "factores") {
        cmp = a.factores.length - b.factores.length;
      } else {
        cmp =
          PRIORIDAD_ESTADO[obtenerEstadoCompetencia(b)] -
          PRIORIDAD_ESTADO[obtenerEstadoCompetencia(a)];
      }
      return sortDir === "asc" ? cmp : -cmp;
    });
    return list;
  }, [detallePuesto, sortCol, sortDir]);

  const competenciasPaginadas = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return competenciasOrdenadas.slice(start, start + pageSize);
  }, [competenciasOrdenadas, currentPage, pageSize]);

  const resumenNombres = useMemo(() => {
    const preview = candidatosAEvaluar
      .slice(0, 4)
      .map((c) => `${c.nombre} ${c.apellido}`)
      .join(", ");
    return candidatosAEvaluar.length > 4 ? `${preview}, ...` : preview;
  }, [candidatosAEvaluar]);

  const limpiarHabilitado = Boolean(
    selectedEmpresaCodigo || selectedPuestoNombre || detallePuesto
  );

  const renderSortHeader = (label: string, col: CompSortColumn) => (
    <button
      type="button"
      onClick={() => handleSort(col)}
      className="inline-flex items-center gap-1.5 font-medium text-[15px] text-[var(--texto-primario)] hover:text-[var(--brand-primario-fuerte)] cursor-pointer select-none"
    >
      <span>{label}</span>
      <SortArrowsIcon
        size={15}
        className={
          sortCol === col
            ? "text-[var(--brand-primario-fuerte)]"
            : "text-[var(--texto-primario)]/70"
        }
      />
      {sortCol === col && (
        <span className="text-[10px] text-[var(--brand-primario-fuerte)]">
          {sortDir === "asc" ? "▲" : "▼"}
        </span>
      )}
    </button>
  );

  return (
    <div className="flex flex-col gap-5">
      {/* Banner superior oscuro de candidatos seleccionados */}
      <div className="rounded-[8px] bg-[var(--brand-primario-fuerte)] text-white shadow-md overflow-hidden">
        <div className="flex flex-wrap items-center justify-between gap-3 px-5 py-3">
          <div className="text-[15px] leading-snug">
            <span className="font-semibold">
              Candidatos a evaluar ({candidatosAEvaluar.length}{" "}
              {candidatosAEvaluar.length === 1
                ? "seleccionado"
                : "seleccionados"}
              ):
            </span>{" "}
            <span className="text-white/90">{resumenNombres}</span>
          </div>

          <button
            type="button"
            onClick={() => setVerListaCandidatos(true)}
            className="inline-flex items-center gap-1.5 text-[14px] font-medium text-[var(--link-fondo-oscuro)] hover:underline cursor-pointer shrink-0"
          >
            <span>Ver lista</span>
            <ChevronDownSmallIcon size={10} />
          </button>
        </div>
      </div>

      {/* Tarjeta 1: Selectores de Empresa y Puesto a evaluar */}
      <Card>
        <h2 className="titulo-h3 text-[var(--texto-primario)] mb-4">
          Evaluación de candidatos
        </h2>

        <div className="grid grid-cols-1 md:grid-cols-[1fr_1fr_auto] gap-4 items-start">
          <FormField
            label="Empresa"
            htmlFor="select-empresa"
            required
            error={
              requiereDesambiguacionEmpresa
                ? "Este puesto existe en varias empresas. Seleccione la empresa."
                : undefined
            }
          >
            <SelectInput
              id="select-empresa"
              placeholder="Seleccionar empresa"
              value={selectedEmpresaCodigo}
              options={empresasDisponibles}
              hasError={requiereDesambiguacionEmpresa}
              onChange={(e) => handleSelectEmpresa(e.target.value)}
            />
          </FormField>

          <FormField label="Puesto a evaluar" htmlFor="select-puesto" required>
            <SelectInput
              id="select-puesto"
              placeholder="Seleccionar puesto"
              value={selectedPuestoNombre}
              options={puestosDisponibles}
              onChange={(e) => handleSelectPuesto(e.target.value)}
            />
          </FormField>

          <div className="flex justify-end md:pt-[24px]">
            <Tooltip content="Restablece la empresa y el puesto seleccionados">
              <Button
                variant="neutral"
                disabled={!limpiarHabilitado}
                onClick={limpiarFiltros}
                leftIcon={<ClearXIcon size={13} />}
              >
                Limpiar
              </Button>
            </Tooltip>
          </div>
        </div>
      </Card>

      {/* Tarjeta 2: Características del puesto seleccionado */}
      <Card className="flex flex-col min-h-[380px]">
        <div className="flex items-start justify-between gap-4 mb-5">
          <div>
            <h2 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
              {detallePuesto ? detallePuesto.nombre : "---"}
            </h2>
            <p className="cuerpo-regular font-semibold text-[var(--texto-primario)] mt-1">
              Empresa:{" "}
              <span className="font-normal">
                {detallePuesto ? detallePuesto.empresa.nombre : "---"}
              </span>
            </p>
          </div>

          <Tooltip
            content={
              detallePuesto
                ? "Actualizar preguntas disponibles del puesto"
                : "Seleccione un puesto para habilitar la actualización"
            }
          >
            <RefreshButton
              disabled={!detallePuesto}
              loading={cargandoDetalle}
              onClick={presionarActualizarPuesto}
              ariaLabel="Actualizar preguntas disponibles del puesto"
            />
          </Tooltip>
        </div>

        {/* Encabezado tabla de competencias */}
        <div className="grid grid-cols-[2fr_1fr_1fr_1.15fr] items-center border-b-2 border-[var(--brand-primario-fuerte)] pb-2.5 px-2">
          <div>{renderSortHeader("Competencia", "competencia")}</div>
          <div>{renderSortHeader("Ponderación", "ponderacion")}</div>
          <div>{renderSortHeader("Factores", "factores")}</div>
          <div>{renderSortHeader("Estado", "estado")}</div>
        </div>

        {/* Cuerpo de tabla */}
        {!detallePuesto ? (
          <div className="flex-1 flex items-center justify-center py-20 px-4 text-center">
            <p className="cuerpo-pequeno text-[var(--texto-primario)]">
              Seleccione un puesto y una empresa para observar características.
            </p>
          </div>
        ) : detallePuesto.competencias.length === 0 ? (
          <div className="flex-1 flex items-center justify-center py-20 px-4 text-center">
            <p className="cuerpo-pequeno text-[var(--estado-error-fuerte)] font-medium">
              El puesto seleccionado no posee competencias asociadas y no puede
              ser evaluado.
            </p>
          </div>
        ) : (
          <>
            <div className="flex flex-col divide-y divide-[#9FA3B0]/80">
              {competenciasPaginadas.map((comp) => {
                const isExpanded = expandedCompIds.has(comp.id);
                const estado = obtenerEstadoCompetencia(comp);
                const cantFactores = comp.factores.length;
                const cantEvaluables = comp.factores.filter(
                  (f) => f.evaluable
                ).length;
                const cantInsuficientes = cantFactores - cantEvaluables;

                const tooltipEstado =
                  estado === "HABILITADO_PARCIAL"
                    ? `${cantInsuficientes} ${
                        cantInsuficientes === 1
                          ? "factor excluido"
                          : "factores excluidos"
                      } (menos de 2 preguntas)`
                    : estado === "INHABILITADO"
                    ? cantFactores === 0
                      ? "Sin factores activos. Bloquea la evaluación."
                      : "Ningún factor tiene al menos 2 preguntas. Bloquea la evaluación."
                    : "";

                const tooltipFactores =
                  estado === "HABILITADO_PARCIAL"
                    ? `${cantEvaluables} de ${cantFactores} factores evaluables`
                    : estado === "INHABILITADO" && cantFactores > 0
                    ? `Ninguno de los ${cantFactores} factores alcanza las 2 preguntas`
                    : cantFactores === 0
                    ? "Sin factores activos asociados"
                    : "";

                return (
                  <div key={comp.id} className="flex flex-col">
                    {/* Fila de competencia */}
                    <button
                      type="button"
                      onClick={() => toggleExpandCompetencia(comp.id)}
                      aria-expanded={isExpanded}
                      className="grid grid-cols-[2fr_1fr_1fr_1.15fr] items-center px-2 py-3.5 text-left text-[15px] hover:bg-white/75 transition-colors cursor-pointer"
                    >
                      <div className="flex items-center gap-2.5 font-medium text-[var(--texto-primario)] pr-3">
                        <TriangleExpandIcon
                          size={10}
                          expanded={isExpanded}
                          className="text-[var(--brand-primario-fuerte)] shrink-0"
                        />
                        <span>{comp.nombre}</span>
                      </div>

                      <div className="tabular-nums text-[var(--texto-primario)]">
                        {comp.puntajeMinimo} / 10
                      </div>

                      <div className="tabular-nums">
                        {estado === "HABILITADO" ? (
                          <span className="text-[var(--texto-primario)]">
                            {cantFactores}
                          </span>
                        ) : (
                          <Tooltip
                            content={tooltipFactores}
                            variant={
                              estado === "HABILITADO_PARCIAL"
                                ? "warning"
                                : "default"
                            }
                          >
                            <span
                              className={
                                estado === "HABILITADO_PARCIAL"
                                  ? "font-semibold text-[var(--estado-advertencia-fuerte)]"
                                  : "font-semibold text-[var(--estado-error-fuerte)]"
                              }
                            >
                              {cantFactores === 0
                                ? "0"
                                : `${cantEvaluables}/${cantFactores}`}
                            </span>
                          </Tooltip>
                        )}
                      </div>

                      <div>
                        {estado === "HABILITADO" && (
                          <span className="font-medium text-[var(--estado-exito-fuerte)]">
                            Habilitado
                          </span>
                        )}

                        {estado === "HABILITADO_PARCIAL" && (
                          <Tooltip content={tooltipEstado} variant="warning">
                            <span className="inline-flex items-center gap-1.5 font-semibold text-[var(--estado-advertencia-fuerte)]">
                              <AlertTriangleIcon
                                size={15}
                                className="shrink-0"
                              />
                              <span>Habilitado</span>
                            </span>
                          </Tooltip>
                        )}

                        {estado === "INHABILITADO" && (
                          <Tooltip content={tooltipEstado}>
                            <span className="font-semibold text-[var(--estado-error-fuerte)]">
                              Inhabilitado
                            </span>
                          </Tooltip>
                        )}
                      </div>
                    </button>

                    {/* Sublista de factores expandida */}
                    {isExpanded && (
                      <div className="bg-[#EFEFF2]/70 border-t border-[#C5C7CE] divide-y divide-[#C5C7CE]/70">
                        {cantFactores === 0 ? (
                          <div className="flex flex-wrap items-center justify-between gap-2 px-8 py-3 text-[14px]">
                            <p className="font-medium text-[var(--estado-error-fuerte)]">
                              Esta competencia no posee factores activos
                              asociados para evaluar.
                            </p>
                          </div>
                        ) : (
                          comp.factores.map((factor, idx) => {
                            const insuficiente = !factor.evaluable;
                            const esAdvertenciaNoBloqueante =
                              insuficiente && estado === "HABILITADO_PARCIAL";
                            const labelPreguntas =
                              factor.cantidadPreguntasDisponibles === 1
                                ? "pregunta en memoria"
                                : "preguntas en memoria";

                            return (
                              <div
                                key={factor.id}
                                className="grid grid-cols-1 md:grid-cols-[2fr_1fr_1fr_1.15fr] items-center gap-y-1 px-2 py-2.5 text-[14px]"
                              >
                                <div className="pl-6 pr-3 text-[var(--texto-primario)] md:col-span-2">
                                  {idx + 1}. {factor.nombre}
                                </div>

                                <div
                                  className={
                                    esAdvertenciaNoBloqueante
                                      ? "pl-6 md:pl-0 font-semibold text-[var(--estado-advertencia-fuerte)]"
                                      : insuficiente
                                      ? "pl-6 md:pl-0 font-semibold text-[var(--estado-error-fuerte)]"
                                      : "pl-6 md:pl-0 text-[var(--texto-secundario)]"
                                  }
                                >
                                  {factor.cantidadPreguntasDisponibles}{" "}
                                  {labelPreguntas}
                                  {esAdvertenciaNoBloqueante && (
                                    <span className="ml-1.5 text-[12px] font-normal">
                                      (excluido)
                                    </span>
                                  )}
                                </div>

                                <div className="pl-6 md:pl-0 flex items-center justify-start">
                                  {insuficiente && (
                                    <button
                                      type="button"
                                      onClick={() =>
                                        presionarIrAAgregarPregunta(
                                          comp.id,
                                          factor.id
                                        )
                                      }
                                      className="text-[14px] font-medium text-[var(--link-fondo-claro)] hover:underline cursor-pointer"
                                    >
                                      Ir a agregar pregunta
                                    </button>
                                  )}
                                </div>
                              </div>
                            );
                          })
                        )}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>

            <div className="mt-auto pt-3 border-t border-[#D9D9D9]">
              <Pagination
                pageSize={pageSize}
                onPageSizeChange={(size) => {
                  setPageSize(size);
                  setCurrentPage(1);
                }}
                totalItems={competenciasOrdenadas.length}
                currentPage={currentPage}
                onPageChange={setCurrentPage}
              />
            </div>
          </>
        )}
      </Card>

      {/* Barra inferior de navegación Atrás / Siguiente */}
      <Card className="py-4">
        <div className="flex items-center justify-between gap-4">
          <Button variant="secondary" onClick={onAtras}>
            Atrás
          </Button>
          <Tooltip
            content={
              !detallePuesto
                ? "Seleccione una empresa y un puesto"
                : "Hay competencias inhabilitadas en este puesto"
            }
            enabled={!detallePuesto || !detallePuesto.evaluable}
          >
            <Button
              variant="primary"
              disabled={!detallePuesto}
              softDisabled={Boolean(detallePuesto && !detallePuesto.evaluable)}
              onClick={presionarSiguiente}
            >
              Siguiente
            </Button>
          </Tooltip>
        </div>
      </Card>

      {/* Modal informativo: se abrió nueva pestaña para dar de alta la pregunta */}
      <FeedbackModal
        open={modalNuevaPestania}
        variant="info"
        iconOverride="refresh"
        title="Agregar pregunta"
        message="Se abrió una nueva pestaña para dar de alta la pregunta. Una vez guardada, presione Actualizar para reflejar los cambios."
        onClose={() => setModalNuevaPestania(false)}
      />

      {/* Modal Flujo alternativo 9.A: Competencias no evaluables */}
      <FeedbackModal
        open={Boolean(modalNoEvaluables)}
        variant="error"
        title="Competencias no evaluables"
        message={
          <div className="space-y-2">
            {modalNoEvaluables && modalNoEvaluables.length > 0 ? (
              <>
                <p>
                  Las siguientes competencias no poseen al menos un factor
                  activo con 2 preguntas disponibles y no pueden ser evaluadas:
                </p>
                <ul className="list-disc pl-5 font-semibold text-[var(--estado-error-fuerte)]">
                  {modalNoEvaluables.map((nombre) => (
                    <li key={nombre}>{nombre}</li>
                  ))}
                </ul>
              </>
            ) : (
              <p>
                El puesto seleccionado no posee competencias válidas y no puede
                ser evaluado.
              </p>
            )}
            <p className="text-[13px] text-[var(--texto-secundario)]">
              Expanda cada competencia inhabilitada para revisar sus factores o
              seleccione otro puesto válido.
            </p>
          </div>
        }
        onClose={() => setModalNoEvaluables(null)}
      />

      {/* Modal de detalle: Lista de candidatos seleccionados ("Ver lista") */}
      <DetailModal
        open={verListaCandidatos}
        title={`Candidatos a evaluar (${candidatosAEvaluar.length})`}
        onClose={() => setVerListaCandidatos(false)}
        summaryFooter={
          <span>
            Total: {candidatosAEvaluar.length}{" "}
            {candidatosAEvaluar.length === 1
              ? "candidato seleccionado"
              : "candidatos seleccionados"}
          </span>
        }
      >
        <div className="overflow-x-auto">
          <table className="w-full min-w-[500px] border-collapse text-left text-[14px]">
            <thead className="sticky top-0 z-10 bg-[var(--superficie-secundaria)]">
              <tr className="border-b-2 border-[var(--brand-primario-fuerte)] text-[var(--texto-primario)]">
                <th className="py-2.5 pr-2 font-semibold w-[76px]">N°</th>
                <th className="py-2.5 px-2 font-semibold">Apellido</th>
                <th className="py-2.5 px-2 font-semibold">Nombre</th>
                <th className="py-2.5 px-2 font-semibold w-[95px]">Tipo</th>
                <th className="py-2.5 pl-2 font-semibold text-right">
                  Documento
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#9FA3B0]/55">
              {candidatosAEvaluar.map((c) => (
                <tr
                  key={c.id}
                  className="hover:bg-white/70 transition-colors"
                >
                  <td className="py-2.5 pr-2 tabular-nums text-[var(--texto-primario)]">
                    {c.id}
                  </td>
                  <td className="py-2.5 px-2 font-medium text-[var(--texto-primario)]">
                    {c.apellido}
                  </td>
                  <td className="py-2.5 px-2 text-[var(--texto-primario)]">
                    {c.nombre}
                  </td>
                  <td className="py-2.5 px-2 text-[var(--texto-secundario)]">
                    {c.tipoDocumento}
                  </td>
                  <td className="py-2.5 pl-2 text-right tabular-nums text-[var(--texto-primario)]">
                    {c.nroDocumento}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </DetailModal>

      {/* Modal error general / 10.A */}
      <FeedbackModal
        open={Boolean(modalError)}
        variant="error"
        title="Atención"
        message={modalError || ""}
        onClose={() => setModalError(null)}
      />
    </div>
  );
}
