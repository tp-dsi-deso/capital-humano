"use client";

import React, { useEffect, useMemo, useRef, useState } from "react";
import {
  Button,
  Card,
  CheckCircleEmptyIcon,
  CheckCircleSelectedIcon,
  ChevronDownSmallIcon,
  ClearXIcon,
  FeedbackModal,
  FilterChip,
  FormField,
  LockIcon,
  Pagination,
  PlusIcon,
  SearchIcon,
  SortArrowsIcon,
  TextInput,
  Tooltip,
} from "@/components/ui";
import { buscarCandidatos } from "@/services/evaluacionService";
import type {
  CandidatoBusquedaDTO,
  CriteriosBusquedaCandidato,
  EstadoDisponibilidadCandidato,
  SortDirection,
} from "@/types/evaluacion";

type SortColumn = "id" | "nombre" | "apellido";

const STACKED_MEDIA_QUERY = "(max-width: 919px)";

export interface PantallaSeleccionCandidatosProps {
  criterios: CriteriosBusquedaCandidato;
  onCriteriosChange: (criterios: CriteriosBusquedaCandidato) => void;
  resultadosBusqueda: CandidatoBusquedaDTO[];
  busquedaEjecutada: boolean;
  onResultadosChange: (
    resultados: CandidatoBusquedaDTO[],
    ejecutada: boolean
  ) => void;
  candidatosAEvaluar: CandidatoBusquedaDTO[];
  onCandidatosAEvaluarChange: (lista: CandidatoBusquedaDTO[]) => void;
  onSiguiente: () => void;
}

function ordenarCandidatos(
  lista: CandidatoBusquedaDTO[],
  column: SortColumn,
  direction: SortDirection
): CandidatoBusquedaDTO[] {
  const sorted = [...lista].sort((a, b) => {
    let cmp = 0;
    if (column === "id") {
      cmp = a.id - b.id;
    } else if (column === "nombre") {
      cmp = a.nombre.localeCompare(b.nombre, "es");
    } else {
      cmp = a.apellido.localeCompare(b.apellido, "es");
    }
    return direction === "asc" ? cmp : -cmp;
  });
  return sorted;
}

export function PantallaSeleccionCandidatosEvaluacion({
  criterios,
  onCriteriosChange,
  resultadosBusqueda,
  busquedaEjecutada,
  onResultadosChange,
  candidatosAEvaluar,
  onCandidatosAEvaluarChange,
  onSiguiente,
}: PantallaSeleccionCandidatosProps) {
  const [buscando, setBuscando] = useState(false);

  // Panel desplegable superpuesto de "Candidatos a evaluar" en modo compacto (< 920px)
  const [listaDesplegada, setListaDesplegada] = useState(false);

  const resultadosSectionRef = useRef<HTMLDivElement | null>(null);

  // Selecciones con checkbox en grilla izquierda y derecha
  const [selectedSearchIds, setSelectedSearchIds] = useState<Set<number>>(
    new Set()
  );
  const [selectedToRemoveIds, setSelectedToRemoveIds] = useState<Set<number>>(
    new Set()
  );

  // Ordenamiento y paginación grilla izquierda (Resultados de búsqueda)
  const [searchSortCol, setSearchSortCol] = useState<SortColumn>("id");
  const [searchSortDir, setSearchSortDir] = useState<SortDirection>("asc");
  const [searchPageSize, setSearchPageSize] = useState<number>(10);
  const [searchPage, setSearchPage] = useState<number>(1);

  // Ordenamiento grilla derecha (Candidatos a evaluar)
  const [evalSortCol, setEvalSortCol] = useState<SortColumn>("id");
  const [evalSortDir, setEvalSortDir] = useState<SortDirection>("asc");

  // Estados aplicados al ejecutar "Buscar" para que "Disponibles" excluya también los ya agregados en lista
  const [estadosAplicados, setEstadosAplicados] = useState<
    EstadoDisponibilidadCandidato[]
  >([]);

  // Modales de error / bloqueo (Flujos alternativos 3.A, 4.A, 5.B)
  const [modalFeedback, setModalFeedback] = useState<{
    open: boolean;
    title: string;
    message: string;
  }>({ open: false, title: "", message: "" });

  useEffect(() => {
    if (typeof window === "undefined") return;
    const mq = window.matchMedia(STACKED_MEDIA_QUERY);
    const handleChange = (event: MediaQueryListEvent) => {
      if (!event.matches) {
        setListaDesplegada(false);
      }
    };
    mq.addEventListener("change", handleChange);
    return () => mq.removeEventListener("change", handleChange);
  }, []);

  useEffect(() => {
    if (!listaDesplegada) return;
    const handleKeyDown = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        setListaDesplegada(false);
      }
    };
    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [listaDesplegada]);

  const idsYaAgregados = useMemo(
    () => new Set(candidatosAEvaluar.map((c) => c.id)),
    [candidatosAEvaluar]
  );

  const tieneAlgunCriterio =
    criterios.nombre.trim().length > 0 ||
    criterios.apellido.trim().length > 0 ||
    criterios.nroCandidato.trim().length > 0 ||
    criterios.estados.length > 0;

  const limpiarHabilitado = busquedaEjecutada || tieneAlgunCriterio;

  const resultadosVisibles = useMemo(() => {
    const soloDisponiblesNoEnLista =
      estadosAplicados.includes("DISPONIBLE") &&
      !estadosAplicados.includes("BLOQUEADO");
    if (!soloDisponiblesNoEnLista) return resultadosBusqueda;
    return resultadosBusqueda.filter(
      (c) => c.evaluable && !idsYaAgregados.has(c.id)
    );
  }, [resultadosBusqueda, estadosAplicados, idsYaAgregados]);

  const resultadosOrdenados = useMemo(
    () => ordenarCandidatos(resultadosVisibles, searchSortCol, searchSortDir),
    [resultadosVisibles, searchSortCol, searchSortDir]
  );

  useEffect(() => {
    const totalPages = Math.max(
      1,
      Math.ceil(resultadosVisibles.length / searchPageSize)
    );
    if (searchPage > totalPages) {
      setSearchPage(totalPages);
    }
  }, [resultadosVisibles.length, searchPageSize, searchPage]);

  const resultadosPaginados = useMemo(() => {
    const start = (searchPage - 1) * searchPageSize;
    return resultadosOrdenados.slice(start, start + searchPageSize);
  }, [resultadosOrdenados, searchPage, searchPageSize]);

  const candidatosAEvaluarOrdenados = useMemo(
    () => ordenarCandidatos(candidatosAEvaluar, evalSortCol, evalSortDir),
    [candidatosAEvaluar, evalSortCol, evalSortDir]
  );

  const seleccionablesEnPagina = useMemo(
    () =>
      resultadosPaginados.filter(
        (c) => c.evaluable && !idsYaAgregados.has(c.id)
      ),
    [resultadosPaginados, idsYaAgregados]
  );

  const todosPaginaSeleccionados =
    seleccionablesEnPagina.length > 0 &&
    seleccionablesEnPagina.every((c) => selectedSearchIds.has(c.id));

  const todosAEvaluarSeleccionados =
    candidatosAEvaluar.length > 0 &&
    candidatosAEvaluar.every((c) => selectedToRemoveIds.has(c.id));

  const seleccionarFiltroEstado = (estado: EstadoDisponibilidadCandidato) => {
    const exists = criterios.estados.includes(estado);
    const nextEstados = exists
      ? criterios.estados.filter((e) => e !== estado)
      : [...criterios.estados, estado];
    onCriteriosChange({ ...criterios, estados: nextEstados });
  };

  const presionarBuscar = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    setBuscando(true);
    try {
      const lista = await buscarCandidatos(criterios);
      setEstadosAplicados([...criterios.estados]);
      onResultadosChange(lista, true);
      setSearchPage(1);
      setSelectedSearchIds(new Set());

      if (
        typeof window !== "undefined" &&
        window.matchMedia(STACKED_MEDIA_QUERY).matches
      ) {
        window.requestAnimationFrame(() => {
          resultadosSectionRef.current?.scrollIntoView({
            behavior: "smooth",
            block: "start",
          });
        });
      }
    } catch (err) {
      setModalFeedback({
        open: true,
        title: "Error de búsqueda",
        message:
          err instanceof Error
            ? err.message
            : "No fue posible obtener los candidatos. Intente nuevamente.",
      });
    } finally {
      setBuscando(false);
    }
  };

  const limpiarFiltros = () => {
    onCriteriosChange({
      nombre: "",
      apellido: "",
      nroCandidato: "",
      estados: [],
    });
    setEstadosAplicados([]);
    onResultadosChange([], false);
    setSelectedSearchIds(new Set());
    setSearchPage(1);
  };

  const handleSortSearch = (col: SortColumn) => {
    if (searchSortCol === col) {
      setSearchSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setSearchSortCol(col);
      setSearchSortDir("asc");
    }
  };

  const handleSortEval = (col: SortColumn) => {
    if (evalSortCol === col) {
      setEvalSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setEvalSortCol(col);
      setEvalSortDir("asc");
    }
  };

  const toggleSelectSearchRow = (candidato: CandidatoBusquedaDTO) => {
    // Flujo alternativo 3.A: intento de seleccionar candidato bloqueado
    if (!candidato.evaluable) {
      setModalFeedback({
        open: true,
        title: "Candidato bloqueado",
        message:
          "El candidato posee un cuestionario activo o en proceso y no puede ser evaluado nuevamente.",
      });
      return;
    }

    if (idsYaAgregados.has(candidato.id)) return;

    setSelectedSearchIds((prev) => {
      const next = new Set(prev);
      if (next.has(candidato.id)) {
        next.delete(candidato.id);
      } else {
        next.add(candidato.id);
      }
      return next;
    });
  };

  const toggleSelectAllSearchPage = () => {
    if (seleccionablesEnPagina.length === 0) return;
    setSelectedSearchIds((prev) => {
      const next = new Set(prev);
      if (todosPaginaSeleccionados) {
        seleccionablesEnPagina.forEach((c) => next.delete(c.id));
      } else {
        seleccionablesEnPagina.forEach((c) => next.add(c.id));
      }
      return next;
    });
  };

  const presionarAgregar = () => {
    // Flujo alternativo 4.A
    if (selectedSearchIds.size === 0) {
      setModalFeedback({
        open: true,
        title: "Selección requerida",
        message:
          "Debe seleccionar uno o más candidatos para agregar a la lista.",
      });
      return;
    }

    const nuevos = resultadosBusqueda.filter(
      (c) =>
        selectedSearchIds.has(c.id) &&
        c.evaluable &&
        !idsYaAgregados.has(c.id)
    );

    if (nuevos.length > 0) {
      onCandidatosAEvaluarChange([...candidatosAEvaluar, ...nuevos]);
    }
    setSelectedSearchIds(new Set());
  };

  const toggleSelectRemoveRow = (candidatoId: number) => {
    setSelectedToRemoveIds((prev) => {
      const next = new Set(prev);
      if (next.has(candidatoId)) {
        next.delete(candidatoId);
      } else {
        next.add(candidatoId);
      }
      return next;
    });
  };

  const toggleSelectAllRemove = () => {
    if (candidatosAEvaluar.length === 0) return;
    if (todosAEvaluarSeleccionados) {
      setSelectedToRemoveIds(new Set());
    } else {
      setSelectedToRemoveIds(new Set(candidatosAEvaluar.map((c) => c.id)));
    }
  };

  const presionarQuitar = () => {
    if (selectedToRemoveIds.size === 0) return;
    const restantes = candidatosAEvaluar.filter(
      (c) => !selectedToRemoveIds.has(c.id)
    );
    onCandidatosAEvaluarChange(restantes);
    setSelectedToRemoveIds(new Set());
  };

  const presionarSiguiente = () => {
    // Flujo alternativo 5.B
    if (candidatosAEvaluar.length === 0) {
      setModalFeedback({
        open: true,
        title: "Lista vacía",
        message: "Debe agregar al menos un candidato para continuar.",
      });
      return;
    }
    setListaDesplegada(false);
    onSiguiente();
  };

  const renderSortButton = (
    label: string,
    col: SortColumn,
    activeCol: SortColumn,
    activeDir: SortDirection,
    onSort: (c: SortColumn) => void
  ) => (
    <button
      type="button"
      onClick={() => onSort(col)}
      className="inline-flex items-center gap-1 font-medium text-[14px] min-[1280px]:text-[15px] text-[var(--texto-primario)] hover:text-[var(--brand-primario-fuerte)] cursor-pointer select-none whitespace-nowrap"
    >
      <span>{label}</span>
      <SortArrowsIcon
        size={14}
        className={
          activeCol === col
            ? "text-[var(--brand-primario-fuerte)]"
            : "text-[var(--texto-primario)]/70"
        }
      />
      {activeCol === col && (
        <span className="text-[10px] text-[var(--brand-primario-fuerte)]">
          {activeDir === "asc" ? "▲" : "▼"}
        </span>
      )}
    </button>
  );

  const renderContenidoCandidatosAEvaluar = (isOverlay: boolean) => (
    <>
      <div className="flex items-center justify-between gap-2.5 mb-3.5">
        <h2
          className={
            isOverlay
              ? "titulo-h3 text-[var(--texto-primario)] text-[19px]"
              : "titulo-h2 text-[var(--texto-primario)] text-[18px] min-[1280px]:text-[22px]"
          }
        >
          Candidatos a evaluar{" "}
          <span className="font-normal">({candidatosAEvaluar.length})</span>
        </h2>

        <div className="flex items-center gap-2 shrink-0">
          <Tooltip
            content="Seleccione candidatos para quitar"
            enabled={selectedToRemoveIds.size === 0}
          >
            <Button
              variant="danger"
              disabled={selectedToRemoveIds.size === 0}
              onClick={presionarQuitar}
              className="px-3.5 py-2 min-[1280px]:px-5 min-[1280px]:py-2.5 text-[14px] min-[1280px]:text-[16px]"
            >
              Quitar
            </Button>
          </Tooltip>

          {isOverlay && (
            <button
              type="button"
              onClick={() => setListaDesplegada(false)}
              aria-label="Cerrar lista de candidatos a evaluar"
              className="inline-flex h-9 w-9 items-center justify-center rounded-[8px] border border-[#C5C7CE] bg-white text-[var(--brand-primario-fuerte)] hover:bg-[#EFEFF2] transition-colors cursor-pointer"
            >
              <ClearXIcon size={13} />
            </button>
          )}
        </div>
      </div>

      {/* Encabezado de tabla */}
      <div className="grid grid-cols-[54px_minmax(0,1fr)_minmax(0,1fr)_34px] min-[1280px]:grid-cols-[75px_minmax(0,1fr)_minmax(0,1fr)_40px] items-center border-b-2 border-[var(--brand-primario-fuerte)] pb-2 px-1.5 min-[1280px]:px-2">
        <div>
          {renderSortButton(
            "N°",
            "id",
            evalSortCol,
            evalSortDir,
            handleSortEval
          )}
        </div>
        <div>
          {renderSortButton(
            "Nombre",
            "nombre",
            evalSortCol,
            evalSortDir,
            handleSortEval
          )}
        </div>
        <div>
          {renderSortButton(
            "Apellido",
            "apellido",
            evalSortCol,
            evalSortDir,
            handleSortEval
          )}
        </div>
        <div className="flex justify-center">
          <Tooltip
            content="Seleccionar todos para quitar"
            enabled={candidatosAEvaluar.length > 0}
          >
            <button
              type="button"
              disabled={candidatosAEvaluar.length === 0}
              onClick={toggleSelectAllRemove}
              aria-label="Seleccionar todos para quitar"
              className={[
                "inline-flex items-center justify-center transition-colors",
                candidatosAEvaluar.length === 0
                  ? "text-[var(--brand-primario-medio)] cursor-disabled-ch"
                  : "text-[var(--brand-primario-fuerte)] cursor-pointer hover:opacity-80",
              ].join(" ")}
            >
              {todosAEvaluarSeleccionados ? (
                <CheckCircleSelectedIcon size={20} />
              ) : (
                <CheckCircleEmptyIcon size={20} />
              )}
            </button>
          </Tooltip>
        </div>
      </div>

      {/* Lista de candidatos seleccionados */}
      <div
        className={
          isOverlay
            ? "flex-1 flex flex-col overflow-y-auto min-h-[150px] max-h-[50dvh]"
            : "flex-1 flex flex-col overflow-y-auto max-h-[540px]"
        }
      >
        {candidatosAEvaluarOrdenados.length === 0 ? (
          <div className="flex-1 flex items-center justify-center py-10 px-4 text-center">
            <p className="cuerpo-pequeno text-[var(--texto-primario)] max-w-[340px]">
              Seleccione por lo menos un candidato en “Resultados de búsqueda” y
              presione Agregar.
            </p>
          </div>
        ) : (
          <div className="flex flex-col divide-y divide-[#9FA3B0]/70">
            {candidatosAEvaluarOrdenados.map((c) => {
              const checked = selectedToRemoveIds.has(c.id);
              return (
                <div
                  key={c.id}
                  role="row"
                  onClick={() => toggleSelectRemoveRow(c.id)}
                  className={[
                    "grid grid-cols-[54px_minmax(0,1fr)_minmax(0,1fr)_34px] min-[1280px]:grid-cols-[75px_minmax(0,1fr)_minmax(0,1fr)_40px] items-center px-1.5 min-[1280px]:px-2 py-2.5 text-[14px] cursor-pointer transition-colors select-none",
                    checked
                      ? "bg-white text-[var(--estado-error-fuerte)] font-semibold outline-2 -outline-offset-2 outline-[var(--estado-error-fuerte)] rounded-[3px] z-10"
                      : "hover:bg-white/80 text-[var(--texto-primario)]",
                  ].join(" ")}
                >
                  <div className="tabular-nums">{c.id}</div>
                  <div className="truncate pr-2">{c.nombre}</div>
                  <div className="truncate pr-2">{c.apellido}</div>
                  <div className="flex justify-center">
                    {checked ? (
                      <span className="text-[var(--estado-error-fuerte)]">
                        <CheckCircleSelectedIcon size={20} />
                      </span>
                    ) : (
                      <span className="text-[var(--brand-primario-fuerte)]">
                        <CheckCircleEmptyIcon size={20} />
                      </span>
                    )}
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </>
  );

  return (
    <>
      <div className="grid grid-cols-1 min-[920px]:grid-cols-[minmax(0,1.28fr)_minmax(310px,0.92fr)] min-[1280px]:grid-cols-[minmax(0,7fr)_minmax(0,5fr)] gap-4 min-[1280px]:gap-6 items-stretch pb-24 min-[920px]:pb-0">
        {/* Columna izquierda: Criterios de búsqueda + Resultados de búsqueda */}
        <div className="min-w-0 flex flex-col gap-4 min-[1280px]:gap-5">
          {/* Tarjeta 1: Criterios de búsqueda */}
          <Card className="@container p-4 min-[1280px]:p-5">
            <form onSubmit={presionarBuscar}>
              <div className="flex items-center gap-2.5 mb-3.5">
                <SearchIcon size={18} className="text-[#1D1B20]" />
                <h2 className="titulo-h3 text-[var(--texto-primario)]">
                  Criterios de búsqueda
                </h2>
              </div>

              <div className="grid grid-cols-1 @[340px]:grid-cols-2 @[540px]:grid-cols-3 gap-3 @[540px]:gap-4">
                <FormField label="Nombre" htmlFor="filtro-nombre">
                  <TextInput
                    id="filtro-nombre"
                    placeholder="Ej: Laura..."
                    value={criterios.nombre}
                    onChange={(e) =>
                      onCriteriosChange({ ...criterios, nombre: e.target.value })
                    }
                  />
                </FormField>

                <FormField label="Apellido" htmlFor="filtro-apellido">
                  <TextInput
                    id="filtro-apellido"
                    placeholder="Ej: Gómez..."
                    value={criterios.apellido}
                    onChange={(e) =>
                      onCriteriosChange({
                        ...criterios,
                        apellido: e.target.value,
                      })
                    }
                  />
                </FormField>

                <FormField
                  label="N° candidato"
                  htmlFor="filtro-nro"
                  className="@[340px]:col-span-2 @[540px]:col-span-1"
                >
                  <TextInput
                    id="filtro-nro"
                    inputMode="numeric"
                    placeholder="Ej: 1001..."
                    value={criterios.nroCandidato}
                    onChange={(e) =>
                      onCriteriosChange({
                        ...criterios,
                        nroCandidato: e.target.value.replace(/[^0-9]/g, ""),
                      })
                    }
                  />
                </FormField>
              </div>

              <div className="mt-3.5 flex flex-wrap items-end justify-between gap-3">
                <div className="flex flex-col gap-1.5">
                  <span className="text-[15px] font-semibold text-[var(--texto-primario)]">
                    Estado
                  </span>
                  <div className="flex flex-wrap items-center gap-2">
                    <Tooltip content="Muestra candidatos habilitados que aún no están en la lista">
                      <FilterChip
                        label="Disponibles"
                        selected={criterios.estados.includes("DISPONIBLE")}
                        onToggle={() => seleccionarFiltroEstado("DISPONIBLE")}
                      />
                    </Tooltip>
                    <Tooltip content="Muestra candidatos con cuestionario activo o en proceso">
                      <FilterChip
                        label="Bloqueados"
                        selected={criterios.estados.includes("BLOQUEADO")}
                        onToggle={() => seleccionarFiltroEstado("BLOQUEADO")}
                        rightIcon={<LockIcon size={14} />}
                      />
                    </Tooltip>
                  </div>
                </div>

                <div className="flex items-center gap-2.5 ml-auto">
                  <Button
                    type="submit"
                    variant="primary"
                    disabled={buscando}
                    className="px-4 py-2.5 @[540px]:px-5"
                  >
                    {buscando ? "Buscando..." : "Buscar"}
                  </Button>
                  <Tooltip content="Limpia los filtros y vacía los resultados de búsqueda">
                    <Button
                      variant="neutral"
                      disabled={!limpiarHabilitado}
                      onClick={limpiarFiltros}
                      leftIcon={<ClearXIcon size={13} />}
                      className="px-4 py-2.5 @[540px]:px-5"
                    >
                      Limpiar
                    </Button>
                  </Tooltip>
                </div>
              </div>
            </form>
          </Card>

          {/* Tarjeta 2: Resultados de búsqueda */}
          <div
            ref={resultadosSectionRef}
            className="scroll-mt-[76px] flex flex-col flex-1"
          >
            <Card className="flex flex-col flex-1 min-h-[450px] p-4 min-[1280px]:p-5">
              <div className="flex items-center justify-between gap-3 mb-3.5">
                <h2 className="titulo-h3 text-[var(--texto-primario)]">
                  Resultados de búsqueda
                </h2>
                <Tooltip
                  content="Seleccione al menos un candidato"
                  enabled={selectedSearchIds.size === 0}
                >
                  <Button
                    variant="primary"
                    leftIcon={<PlusIcon size={12} />}
                    disabled={selectedSearchIds.size === 0}
                    onClick={presionarAgregar}
                    className="px-4 py-2 min-[1280px]:px-5 min-[1280px]:py-2.5 text-[15px] min-[1280px]:text-[16px]"
                  >
                    Agregar
                  </Button>
                </Tooltip>
              </div>

              {/* Encabezado de tabla */}
              <div className="grid grid-cols-[56px_minmax(0,1fr)_minmax(0,1fr)_36px] min-[1280px]:grid-cols-[84px_minmax(0,1fr)_minmax(0,1fr)_44px] items-center border-b-2 border-[var(--brand-primario-fuerte)] pb-2 px-1.5 min-[1280px]:px-2">
                <div>
                  {renderSortButton(
                    "N°",
                    "id",
                    searchSortCol,
                    searchSortDir,
                    handleSortSearch
                  )}
                </div>
                <div>
                  {renderSortButton(
                    "Nombre",
                    "nombre",
                    searchSortCol,
                    searchSortDir,
                    handleSortSearch
                  )}
                </div>
                <div>
                  {renderSortButton(
                    "Apellido",
                    "apellido",
                    searchSortCol,
                    searchSortDir,
                    handleSortSearch
                  )}
                </div>
                <div className="flex justify-center">
                  <Tooltip
                    content="Seleccionar todos los disponibles de esta página"
                    enabled={seleccionablesEnPagina.length > 0}
                  >
                    <button
                      type="button"
                      disabled={seleccionablesEnPagina.length === 0}
                      onClick={toggleSelectAllSearchPage}
                      aria-label="Seleccionar todos los disponibles de esta página"
                      className={[
                        "inline-flex items-center justify-center transition-colors",
                        seleccionablesEnPagina.length === 0
                          ? "text-[var(--brand-primario-medio)] cursor-disabled-ch"
                          : "text-[var(--brand-primario-fuerte)] cursor-pointer hover:opacity-80",
                      ].join(" ")}
                    >
                      {todosPaginaSeleccionados ? (
                        <CheckCircleSelectedIcon size={20} />
                      ) : (
                        <CheckCircleEmptyIcon size={20} />
                      )}
                    </button>
                  </Tooltip>
                </div>
              </div>

              {/* Cuerpo de tabla */}
              <div className="flex-1 flex flex-col">
                {!busquedaEjecutada ? (
                  <div className="flex-1 flex items-center justify-center py-14 px-5 text-center">
                    <p className="cuerpo-pequeno text-[var(--texto-primario)] max-w-[430px]">
                      Llene algún campo para filtrar la búsqueda o solo presione
                      “Buscar” para ver todos los resultados
                    </p>
                  </div>
                ) : resultadosPaginados.length === 0 ? (
                  <div className="flex-1 flex items-center justify-center py-14 px-5 text-center">
                    <p className="cuerpo-pequeno text-[var(--texto-primario)] max-w-[430px]">
                      No se han encontrado resultados con los criterios de
                      búsqueda ingresados
                    </p>
                  </div>
                ) : (
                  <div className="flex flex-col divide-y divide-[#9FA3B0]/70">
                    {resultadosPaginados.map((candidato) => {
                      const yaAgregado = idsYaAgregados.has(candidato.id);
                      const seleccionado = selectedSearchIds.has(candidato.id);
                      const bloqueado = !candidato.evaluable;

                      return (
                        <div
                          key={candidato.id}
                          role="row"
                          onClick={() => toggleSelectSearchRow(candidato)}
                          className={[
                            "grid grid-cols-[56px_minmax(0,1fr)_minmax(0,1fr)_36px] min-[1280px]:grid-cols-[84px_minmax(0,1fr)_minmax(0,1fr)_44px] items-center px-1.5 min-[1280px]:px-2 py-2.5 text-[14px] transition-colors select-none",
                            bloqueado
                              ? "bg-[#E2E2E4] text-[var(--texto-secundario)] cursor-pointer hover:bg-[#dadadd]"
                              : yaAgregado
                              ? "bg-[#ECEEF4] text-[var(--texto-secundario)] cursor-default"
                              : seleccionado
                              ? "bg-white text-[var(--brand-primario-fuerte)] font-bold outline-2 -outline-offset-2 outline-[var(--brand-primario-fuerte)] rounded-[3px] cursor-pointer z-10"
                              : "bg-transparent text-[var(--texto-primario)] hover:bg-white/80 cursor-pointer",
                          ].join(" ")}
                        >
                          <div className="tabular-nums">{candidato.id}</div>
                          <div className="truncate pr-2">
                            {candidato.nombre}
                          </div>
                          <div className="flex items-center gap-1.5 truncate pr-2">
                            <span className="truncate">
                              {candidato.apellido}
                            </span>
                            {yaAgregado && (
                              <span className="shrink-0 rounded bg-[var(--brand-primario-fuerte)]/10 px-1.5 py-0.5 text-[11px] font-medium text-[var(--brand-primario-fuerte)]">
                                En lista
                              </span>
                            )}
                          </div>
                          <div className="flex justify-center">
                            {bloqueado ? (
                              <Tooltip content="Candidato con cuestionario activo o en proceso">
                                <span className="text-[var(--texto-secundario)]">
                                  <LockIcon size={16} />
                                </span>
                              </Tooltip>
                            ) : yaAgregado ? (
                              <Tooltip content="Ya agregado a Candidatos a evaluar">
                                <span className="text-[var(--brand-primario-medio)]">
                                  <CheckCircleSelectedIcon size={20} />
                                </span>
                              </Tooltip>
                            ) : seleccionado ? (
                              <span className="text-[var(--brand-primario-fuerte)]">
                                <CheckCircleSelectedIcon size={20} />
                              </span>
                            ) : (
                              <span className="text-[var(--brand-primario-fuerte)]">
                                <CheckCircleEmptyIcon size={20} />
                              </span>
                            )}
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>

              {/* Paginación */}
              <div className="mt-auto pt-2 border-t border-[var(--borde-neutro)]">
                <Pagination
                  pageSize={searchPageSize}
                  onPageSizeChange={(size) => {
                    setSearchPageSize(size);
                    setSearchPage(1);
                  }}
                  totalItems={resultadosVisibles.length}
                  currentPage={searchPage}
                  onPageChange={setSearchPage}
                />
              </div>
            </Card>
          </div>
        </div>

        {/* Columna derecha (>= 920px): Candidatos a evaluar (N) + botón Siguiente */}
        <div className="hidden min-[920px]:flex min-w-0 flex-col">
          <Card className="flex flex-col flex-1 min-h-[580px] p-4 min-[1280px]:p-5">
            {renderContenidoCandidatosAEvaluar(false)}

            <div className="mt-auto pt-4 border-t border-[var(--borde-divisor)] flex justify-end">
              <Tooltip
                content="Agregue al menos un candidato"
                enabled={candidatosAEvaluar.length === 0}
              >
                <Button
                  variant="primary"
                  disabled={candidatosAEvaluar.length === 0}
                  onClick={presionarSiguiente}
                >
                  Siguiente
                </Button>
              </Tooltip>
            </div>
          </Card>
        </div>
      </div>

      {/* Modo compacto (< 920px): Backdrop + Panel desplegable + Barra inferior fija */}
      {listaDesplegada && (
        <div
          aria-hidden="true"
          onClick={() => setListaDesplegada(false)}
          className="fixed inset-0 z-30 bg-black/45 backdrop-blur-[1px] min-[920px]:hidden"
        />
      )}

      <div className="fixed bottom-0 inset-x-0 z-40 flex flex-col min-[920px]:hidden">
        {listaDesplegada && (
          <div
            role="dialog"
            aria-label="Lista de candidatos a evaluar"
            className="mx-auto w-full max-w-[920px] px-2.5 sm:px-4"
          >
            <div className="flex flex-col rounded-t-[10px] border-t-2 border-x border-[var(--brand-primario-fuerte)] bg-[var(--superficie-secundaria)] p-4 shadow-[0_-10px_28px_rgba(37,46,78,0.24)]">
              {renderContenidoCandidatosAEvaluar(true)}
            </div>
          </div>
        )}

        <div className="w-full border-t-2 border-[var(--brand-primario-fuerte)] bg-[var(--superficie-primaria)] shadow-[0_-4px_16px_rgba(37,46,78,0.16)]">
          <div className="mx-auto flex max-w-[920px] flex-wrap items-center justify-between gap-2.5 px-3 sm:px-4 py-3">
            <div className="flex items-center gap-2.5 min-w-0">
              <span
                aria-live="polite"
                className="inline-flex h-8 min-w-[32px] items-center justify-center rounded-full bg-[var(--brand-primario-fuerte)] px-2.5 text-[14px] font-bold text-white tabular-nums shrink-0"
              >
                {candidatosAEvaluar.length}
              </span>
              <div className="flex flex-col leading-tight min-w-0">
                <span className="text-[14px] sm:text-[15px] font-semibold text-[var(--texto-primario)] truncate">
                  Candidatos a evaluar
                </span>
                <span className="text-[12px] text-[var(--texto-secundario)]">
                  {candidatosAEvaluar.length === 1
                    ? "1 seleccionado"
                    : `${candidatosAEvaluar.length} seleccionados`}
                </span>
              </div>
            </div>

            <div className="flex items-center gap-2 sm:gap-2.5 shrink-0 ml-auto">
              <Button
                variant="secondary"
                aria-expanded={listaDesplegada}
                onClick={() => setListaDesplegada((prev) => !prev)}
                rightIcon={
                  <ChevronDownSmallIcon
                    size={10}
                    className={`transition-transform duration-150 ${
                      listaDesplegada ? "" : "rotate-180"
                    }`}
                  />
                }
                className="px-3.5 py-2 text-[14px] sm:text-[15px]"
              >
                Ver lista
              </Button>

              <Tooltip
                content="Agregue al menos un candidato"
                enabled={candidatosAEvaluar.length === 0}
              >
                <Button
                  variant="primary"
                  disabled={candidatosAEvaluar.length === 0}
                  onClick={presionarSiguiente}
                  className="px-4 py-2 text-[14px] sm:text-[15px]"
                >
                  Siguiente
                </Button>
              </Tooltip>
            </div>
          </div>
        </div>
      </div>

      <FeedbackModal
        open={modalFeedback.open}
        variant="error"
        title={modalFeedback.title}
        message={modalFeedback.message}
        onClose={() => setModalFeedback((prev) => ({ ...prev, open: false }))}
      />
    </>
  );
}
