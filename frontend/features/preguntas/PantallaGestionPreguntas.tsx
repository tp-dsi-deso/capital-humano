"use client";

import React, { useCallback, useEffect, useMemo, useState } from "react";
import { useRouter, useSearchParams } from "next/navigation";
import {
  Button,
  Card,
  ClearXIcon,
  DetailModal,
  EditPencilIcon,
  EyeIcon,
  FeedbackModal,
  FilterChip,
  FormField,
  LockIcon,
  Navbar,
  PageHeader,
  Pagination,
  PlusIcon,
  SearchIcon,
  SortArrowsIcon,
  SpinnerStatusIcon,
  TextInput,
  Tooltip,
} from "@/components/ui";
import { ApiNegocioError } from "@/lib/apiClient";
import {
  buscarPreguntas,
  eliminarPregunta,
  obtenerDetallePregunta,
} from "@/services/preguntaService";
import type { SortDirection } from "@/types/evaluacion";
import type {
  CriteriosBusquedaPregunta,
  EstadoUsoPregunta,
  PreguntaBusquedaDTO,
  PreguntaDetalleDTO,
} from "@/types/pregunta";

type SortColumn = "competencia" | "factor" | "pregunta";

export function PantallaGestionPreguntas() {
  const router = useRouter();
  const searchParams = useSearchParams();

  const [criterios, setCriterios] = useState<CriteriosBusquedaPregunta>({
    competencia: "",
    factor: "",
    nombre: "",
    estados: [],
  });

  const [resultados, setResultados] = useState<PreguntaBusquedaDTO[]>([]);
  const [busquedaEjecutada, setBusquedaEjecutada] = useState(false);
  const [buscando, setBuscando] = useState(false);

  const [selectedId, setSelectedId] = useState<number | null>(null);

  // Ordenamiento y paginación client-side
  const [sortCol, setSortCol] = useState<SortColumn>("competencia");
  const [sortDir, setSortDir] = useState<SortDirection>("asc");
  const [pageSize, setPageSize] = useState<number>(10);
  const [currentPage, setCurrentPage] = useState<number>(1);

  // Modal de detalle de pregunta
  const [detalleModal, setDetalleModal] = useState<PreguntaDetalleDTO | null>(
    null
  );
  const [cargandoDetalle, setCargandoDetalle] = useState(false);

  // Modal de confirmación de baja con detalles completos
  const [confirmandoBajaDetalle, setConfirmandoBajaDetalle] =
    useState<PreguntaDetalleDTO | null>(null);
  const [eliminando, setEliminando] = useState(false);

  // Modales de feedback
  const [modalFeedback, setModalFeedback] = useState<{
    open: boolean;
    variant: "error" | "success" | "info";
    title: string;
    message: string;
    detalles?: string[];
  }>({ open: false, variant: "info", title: "", message: "" });

  const mostrarError = (title: string, err: unknown, fallback: string) => {
    if (err instanceof ApiNegocioError) {
      setModalFeedback({
        open: true,
        variant: "error",
        title,
        message: err.message,
        detalles: err.detalles ?? err.errores,
      });
    } else {
      setModalFeedback({
        open: true,
        variant: "error",
        title,
        message: err instanceof Error ? err.message : fallback,
      });
    }
  };

  const ejecutarBusqueda = useCallback(
    async (criteriosAUsar: CriteriosBusquedaPregunta) => {
      setBuscando(true);
      try {
        const lista = await buscarPreguntas(criteriosAUsar);
        setResultados(lista);
        setBusquedaEjecutada(true);
        setCurrentPage(1);
        setSelectedId(null);
      } catch (err) {
        mostrarError(
          "Error de búsqueda",
          err,
          "No fue posible consultar las preguntas."
        );
      } finally {
        setBuscando(false);
      }
    },
    []
  );

  useEffect(() => {
    if (searchParams.get("refrescar") === "1") {
      ejecutarBusqueda({
        competencia: "",
        factor: "",
        nombre: "",
        estados: [],
      });
    }
  }, [searchParams, ejecutarBusqueda]);

  const tieneAlgunCriterio =
    criterios.competencia.trim().length > 0 ||
    criterios.factor.trim().length > 0 ||
    criterios.nombre.trim().length > 0 ||
    criterios.estados.length > 0;

  const limpiarHabilitado = busquedaEjecutada || tieneAlgunCriterio;

  const preguntaSeleccionada = useMemo(
    () => resultados.find((p) => p.id === selectedId) ?? null,
    [resultados, selectedId]
  );

  const resultadosOrdenados = useMemo(() => {
    const list = [...resultados];
    list.sort((a, b) => {
      let cmp = 0;
      if (sortCol === "competencia") {
        cmp = a.nombreCompetencia.localeCompare(b.nombreCompetencia, "es");
      } else if (sortCol === "factor") {
        cmp = a.nombreFactor.localeCompare(b.nombreFactor, "es");
      } else {
        cmp = a.nombrePregunta.localeCompare(b.nombrePregunta, "es");
      }
      return sortDir === "asc" ? cmp : -cmp;
    });
    return list;
  }, [resultados, sortCol, sortDir]);

  const resultadosPaginados = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return resultadosOrdenados.slice(start, start + pageSize);
  }, [resultadosOrdenados, currentPage, pageSize]);

  const toggleEstadoChip = (estado: EstadoUsoPregunta) => {
    const exists = criterios.estados.includes(estado);
    const nextEstados = exists
      ? criterios.estados.filter((e) => e !== estado)
      : [...criterios.estados, estado];
    setCriterios({ ...criterios, estados: nextEstados });
  };

  const presionarBuscar = async (e?: React.FormEvent) => {
    if (e) e.preventDefault();
    await ejecutarBusqueda(criterios);
  };

  const limpiarFiltros = () => {
    setCriterios({
      competencia: "",
      factor: "",
      nombre: "",
      estados: [],
    });
    setResultados([]);
    setBusquedaEjecutada(false);
    setSelectedId(null);
    setCurrentPage(1);
  };

  const handleSort = (col: SortColumn) => {
    if (sortCol === col) {
      setSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setSortCol(col);
      setSortDir("asc");
    }
  };

  const handleRowClick = (pregunta: PreguntaBusquedaDTO) => {
    if (!pregunta.editable) {
      setSelectedId(null);
      setModalFeedback({
        open: true,
        variant: "error",
        title: "Pregunta bloqueada",
        message:
          "La pregunta seleccionada se encuentra en uso o posee historial en evaluaciones y no puede ser modificada ni eliminada.",
      });
      return;
    }

    setSelectedId((prev) => (prev === pregunta.id ? null : pregunta.id));
  };

  const handleVerDetalle = async (
    e: React.MouseEvent,
    codigoPregunta: number
  ) => {
    e.stopPropagation();
    if (cargandoDetalle) return;
    setCargandoDetalle(true);
    try {
      const detalle = await obtenerDetallePregunta(codigoPregunta);
      setDetalleModal(detalle);
    } catch (err) {
      mostrarError(
        "Error al cargar detalle",
        err,
        "No se pudo obtener el detalle de la pregunta."
      );
    } finally {
      setCargandoDetalle(false);
    }
  };

  const handleModificar = () => {
    if (!preguntaSeleccionada || !preguntaSeleccionada.editable) return;
    router.push(`/preguntas/${preguntaSeleccionada.id}/editar`);
  };

  const handleSolicitarEliminar = async () => {
    if (
      !preguntaSeleccionada ||
      !preguntaSeleccionada.editable ||
      cargandoDetalle
    ) {
      return;
    }

    setCargandoDetalle(true);
    try {
      const detalle = await obtenerDetallePregunta(preguntaSeleccionada.id);
      setConfirmandoBajaDetalle(detalle);
    } catch (err) {
      mostrarError(
        "Error al cargar pregunta",
        err,
        "No se pudo obtener el detalle de la pregunta a eliminar."
      );
    } finally {
      setCargandoDetalle(false);
    }
  };

  const handleConfirmarEliminar = async () => {
    if (!confirmandoBajaDetalle) return;
    const nombreEliminada = confirmandoBajaDetalle.nombrePregunta;
    const idEliminar = confirmandoBajaDetalle.id;

    setEliminando(true);
    try {
      await eliminarPregunta(idEliminar);
      setConfirmandoBajaDetalle(null);
      setSelectedId(null);

      const actualizada = await buscarPreguntas(criterios);
      setResultados(actualizada);
      setCurrentPage((prev) => {
        const maxPage = Math.max(1, Math.ceil(actualizada.length / pageSize));
        return Math.min(prev, maxPage);
      });

      setModalFeedback({
        open: true,
        variant: "success",
        title: "Pregunta eliminada",
        message: `Los datos de la pregunta "${nombreEliminada}" han sido eliminados del sistema.`,
      });
    } catch (err) {
      setConfirmandoBajaDetalle(null);
      mostrarError(
        "No se pudo eliminar la pregunta",
        err,
        "Ocurrió un error al eliminar la pregunta."
      );
    } finally {
      setEliminando(false);
    }
  };

  const renderSortHeader = (label: string, col: SortColumn) => (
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

  const detalleFooterNote = useMemo(() => {
    if (!detalleModal) return null;
    if (detalleModal.estadoUso === "LIBRE" && detalleModal.editable) {
      return {
        variant: "success" as const,
        text: "Pregunta disponible para modificación o eliminación (sin cuestionarios asociados)",
      };
    }
    if (detalleModal.estadoUso === "EN_CURSO") {
      return {
        variant: "error" as const,
        text: "Pregunta en curso: asociada actualmente a un cuestionario activo o en proceso (no modificable ni eliminable)",
      };
    }
    return {
      variant: "error" as const,
      text: "Pregunta bloqueada: posee historial en evaluaciones finalizadas (no modificable ni eliminable)",
    };
  }, [detalleModal]);

  const renderCabeceraPreguntaDetalle = (detalle: PreguntaDetalleDTO) => (
    <div className="space-y-3 text-[14px]">
      <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
        <div>
          <p className="font-bold text-[var(--texto-primario)]">Competencia</p>
          <p className="text-[var(--texto-primario)] mt-0.5">
            {detalle.nombreCompetencia}
          </p>
        </div>
        <div>
          <p className="font-bold text-[var(--texto-primario)]">Factor</p>
          <p className="text-[var(--texto-primario)] mt-0.5">
            {detalle.nombreFactor}
          </p>
        </div>
      </div>

      <div>
        <p className="font-bold text-[var(--texto-primario)]">Enunciado</p>
        <p className="text-[var(--texto-primario)] mt-0.5 leading-relaxed">
          {detalle.enunciado}
        </p>
      </div>

      <div>
        <p className="font-bold text-[var(--texto-primario)]">Descripción</p>
        {detalle.descripcion ? (
          <p className="text-[var(--texto-primario)] mt-0.5 leading-relaxed">
            {detalle.descripcion}
          </p>
        ) : (
          <p className="italic text-[var(--texto-secundario)] mt-0.5">
            Sin descripción.
          </p>
        )}
      </div>
    </div>
  );

  const renderTablaOpcionesDetalle = (
    detalle: PreguntaDetalleDTO,
    isDanger = false
  ) => (
    <div className="overflow-x-auto">
      <table className="w-full min-w-[480px] border-collapse text-left text-[14px]">
        <thead className="sticky top-0 z-10 bg-[var(--superficie-secundaria)]">
          <tr
            className={`border-b-2 ${
              isDanger
                ? "border-[var(--estado-error-fuerte)]/60"
                : "border-[var(--brand-primario-fuerte)]"
            } text-[var(--texto-primario)]`}
          >
            <th className="py-2.5 pr-2 font-semibold w-[48px]">N°</th>
            <th className="py-2.5 px-2 font-semibold">Opción de respuesta</th>
            <th className="py-2.5 pl-2 font-semibold text-right w-[125px]">
              Ponderación
            </th>
          </tr>
        </thead>
        <tbody className="divide-y divide-[var(--borde-divisor)]/55">
          {detalle.opciones.map((op) => (
            <tr
              key={op.orden}
              className="hover:bg-white/70 transition-colors"
            >
              <td className="py-2.5 pr-2 tabular-nums text-[var(--texto-primario)]">
                {op.orden}
              </td>
              <td className="py-2.5 px-2 text-[var(--texto-primario)]">
                {op.descripcion}
              </td>
              <td className="py-2.5 pl-2 text-right tabular-nums font-medium text-[var(--texto-primario)]">
                {op.ponderacion} pts
              </td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );

  return (
    <div className="min-h-screen flex flex-col bg-preguntas-surface">
      <Navbar
        activeSection="preguntas"
        onNavigate={(href) => router.push(href)}
      />

      <main className="mx-auto w-full max-w-[1440px] flex-1 px-3 sm:px-4 min-[1280px]:px-6 2xl:px-8 py-5 sm:py-6 flex flex-col gap-5 animate-view-enter">
        <PageHeader
          title="Gestor de preguntas"
          subtitle="Administre, consulte y gestione las preguntas asociadas a cada competencia y factor para las evaluaciones."
          onBack={() => router.push("/consultor")}
        />

        {/* Tarjeta 1: Criterios de búsqueda */}
        <Card>
          <form onSubmit={presionarBuscar}>
            <div className="flex items-center gap-2.5 mb-4">
              <SearchIcon size={18} className="text-[#1D1B20]" />
              <h2 className="titulo-h3 text-[var(--texto-primario)]">
                Criterios de búsqueda
              </h2>
            </div>

            <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
              <FormField label="Competencia" htmlFor="filtro-comp">
                <TextInput
                  id="filtro-comp"
                  placeholder="Todas las competencias"
                  value={criterios.competencia}
                  onChange={(e) =>
                    setCriterios({ ...criterios, competencia: e.target.value })
                  }
                />
              </FormField>

              <FormField label="Factor" htmlFor="filtro-factor">
                <TextInput
                  id="filtro-factor"
                  placeholder="Todos los factores"
                  value={criterios.factor}
                  onChange={(e) =>
                    setCriterios({ ...criterios, factor: e.target.value })
                  }
                />
              </FormField>

              <FormField label="Nombre de pregunta" htmlFor="filtro-nombre">
                <TextInput
                  id="filtro-nombre"
                  placeholder="Ej: Patrón Adapter..."
                  value={criterios.nombre}
                  onChange={(e) =>
                    setCriterios({ ...criterios, nombre: e.target.value })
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
                  <Tooltip content="Preguntas sin cuestionarios asociados (editables y eliminables)">
                    <FilterChip
                      label="Libres"
                      selected={criterios.estados.includes("LIBRE")}
                      onToggle={() => toggleEstadoChip("LIBRE")}
                    />
                  </Tooltip>
                  <Tooltip content="Preguntas usadas en un cuestionario activo o en proceso">
                    <FilterChip
                      label="En curso"
                      selected={criterios.estados.includes("EN_CURSO")}
                      onToggle={() => toggleEstadoChip("EN_CURSO")}
                      rightIcon={<SpinnerStatusIcon size={15} />}
                    />
                  </Tooltip>
                  <Tooltip content="Preguntas con historial en evaluaciones finalizadas">
                    <FilterChip
                      label="Bloqueadas"
                      selected={criterios.estados.includes("BLOQUEADA")}
                      onToggle={() => toggleEstadoChip("BLOQUEADA")}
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
                    onClick={limpiarFiltros}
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
        <Card className="flex flex-col flex-1 min-h-[440px]">
          <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
            <h2 className="titulo-h3 text-[var(--texto-primario)]">
              Resultados de búsqueda
            </h2>

            <div className="flex flex-wrap items-center gap-2.5">
              <Button
                variant="primary"
                leftIcon={<PlusIcon size={12} />}
                onClick={() => router.push("/preguntas/alta")}
              >
                Agregar
              </Button>

              <Tooltip
                content="Primero debe seleccionar una pregunta"
                enabled={!preguntaSeleccionada}
              >
                <Button
                  variant="primary"
                  leftIcon={<EditPencilIcon size={16} />}
                  disabled={!preguntaSeleccionada}
                  onClick={handleModificar}
                >
                  Modificar
                </Button>
              </Tooltip>

              <Tooltip
                content="Primero debe seleccionar una pregunta"
                enabled={!preguntaSeleccionada}
              >
                <Button
                  variant="danger"
                  disabled={!preguntaSeleccionada}
                  onClick={handleSolicitarEliminar}
                >
                  Eliminar
                </Button>
              </Tooltip>
            </div>
          </div>

          <div className="overflow-x-auto flex-1 flex flex-col">
            <div className="min-w-[700px] flex-1 flex flex-col">
              <div className="grid grid-cols-[1.1fr_1.15fr_2fr_76px] items-center border-b-2 border-[var(--brand-primario-fuerte)] pb-2.5 px-2">
                <div>{renderSortHeader("Competencia", "competencia")}</div>
                <div>{renderSortHeader("Factor", "factor")}</div>
                <div>{renderSortHeader("Pregunta", "pregunta")}</div>
                <span aria-hidden="true" />
              </div>

              {!busquedaEjecutada ? (
                <div className="flex-1 flex items-center justify-center py-16 px-6 text-center">
                  <p className="cuerpo-pequeno text-[var(--texto-primario)] max-w-[460px]">
                    Llene algún campo para filtrar la búsqueda o solo presione
                    “Buscar” para ver todos los resultados
                  </p>
                </div>
              ) : resultadosPaginados.length === 0 ? (
                <div className="flex-1 flex items-center justify-center py-16 px-6 text-center">
                  <p className="cuerpo-pequeno text-[var(--texto-primario)] max-w-[460px]">
                    No se han encontrado resultados con los criterios de
                    búsqueda ingresados
                  </p>
                </div>
              ) : (
                <div className="flex flex-col divide-y divide-[#9FA3B0]/70">
                  {resultadosPaginados.map((p) => {
                    const seleccionada = selectedId === p.id;
                    const noEditable = !p.editable;

                    return (
                      <div
                        key={p.id}
                        role="row"
                        onClick={() => handleRowClick(p)}
                        className={[
                          "grid grid-cols-[1.1fr_1.15fr_2fr_76px] items-center px-2 py-3 text-[14px] transition-colors select-none cursor-pointer",
                          noEditable
                            ? "bg-[#E2E2E4] text-[var(--texto-secundario)] hover:bg-[#dadadd]"
                            : seleccionada
                            ? "bg-white text-[var(--brand-primario-fuerte)] outline-2 -outline-offset-2 outline-[var(--brand-primario-fuerte)] rounded-[3px] z-10"
                            : "bg-transparent text-[var(--texto-primario)] hover:bg-white/80",
                        ].join(" ")}
                      >
                        <div
                          className={`truncate pr-3 ${
                            seleccionada ? "font-bold" : ""
                          }`}
                        >
                          {p.nombreCompetencia}
                        </div>

                        <div
                          className={`truncate pr-3 ${
                            seleccionada ? "font-bold" : ""
                          }`}
                        >
                          {p.nombreFactor}
                        </div>

                        <div className="min-w-0 pr-3">
                          <p
                            className={`truncate ${
                              seleccionada
                                ? "font-bold text-[var(--brand-primario-fuerte)]"
                                : "font-medium text-[var(--texto-primario)]"
                            }`}
                          >
                            {p.nombrePregunta}
                          </p>
                          <p className="truncate text-[13px] text-[var(--texto-secundario)] mt-0.5">
                            {p.enunciado}
                          </p>
                        </div>

                        <div className="flex items-center justify-end gap-2.5 pr-1">
                          {p.estadoUso === "BLOQUEADA" && (
                            <Tooltip content="Pregunta bloqueada (posee historial en evaluaciones)">
                              <span className="text-[var(--texto-secundario)]">
                                <LockIcon size={16} />
                              </span>
                            </Tooltip>
                          )}
                          {p.estadoUso === "EN_CURSO" && (
                            <Tooltip content="Pregunta en curso (en cuestionario activo)">
                              <span className="text-[var(--texto-secundario)]">
                                <SpinnerStatusIcon size={16} />
                              </span>
                            </Tooltip>
                          )}

                          <Tooltip content="Ver detalle de pregunta">
                            <button
                              type="button"
                              onClick={(e) => handleVerDetalle(e, p.id)}
                              aria-label={`Ver detalle de ${p.nombrePregunta}`}
                              className="inline-flex h-8 w-8 items-center justify-center rounded-full text-[var(--brand-primario-fuerte)] hover:bg-[var(--brand-primario-fuerte)]/10 transition-colors cursor-pointer"
                            >
                              <EyeIcon size={19} />
                            </button>
                          </Tooltip>
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          </div>

          <div className="mt-auto pt-2 border-t border-[#D9D9D9]">
            <Pagination
              pageSize={pageSize}
              pageSizeOptions={[10, 25, 50]}
              onPageSizeChange={(size) => {
                setPageSize(size);
                setCurrentPage(1);
              }}
              totalItems={resultados.length}
              currentPage={currentPage}
              onPageChange={setCurrentPage}
            />
          </div>
        </Card>
      </main>

      {/* Modal: Detalles de pregunta */}
      <DetailModal
        open={Boolean(detalleModal)}
        title={
          detalleModal
            ? `Detalles de pregunta #${detalleModal.id} - ${detalleModal.nombrePregunta}`
            : ""
        }
        onClose={() => setDetalleModal(null)}
        headerContent={
          detalleModal && renderCabeceraPreguntaDetalle(detalleModal)
        }
        summaryFooter={
          detalleModal && (
            <span>
              Total ponderación:{" "}
              {detalleModal.opciones.reduce(
                (acc, o) => acc + o.ponderacion,
                0
              )}{" "}
              puntos
            </span>
          )
        }
        footerNote={detalleFooterNote?.text}
        footerNoteVariant={detalleFooterNote?.variant}
      >
        {detalleModal && renderTablaOpcionesDetalle(detalleModal)}
      </DetailModal>

      {/* Modal: Confirmación de baja */}
      <DetailModal
        open={Boolean(confirmandoBajaDetalle)}
        variant="danger"
        title={
          confirmandoBajaDetalle
            ? `¿Eliminar pregunta? #${confirmandoBajaDetalle.id} - ${confirmandoBajaDetalle.nombrePregunta}`
            : ""
        }
        onClose={() => !eliminando && setConfirmandoBajaDetalle(null)}
        disableBackdropClose={eliminando}
        headerContent={
          confirmandoBajaDetalle &&
          renderCabeceraPreguntaDetalle(confirmandoBajaDetalle)
        }
        summaryFooter={
          confirmandoBajaDetalle && (
            <span>
              Total ponderación:{" "}
              {confirmandoBajaDetalle.opciones.reduce(
                (acc, o) => acc + o.ponderacion,
                0
              )}{" "}
              puntos
            </span>
          )
        }
        footerNote="Se eliminará la pregunta y todas las opciones de respuesta asociadas."
        footerNoteVariant="error"
        actions={
          <div className="w-full flex items-center justify-between gap-3">
            <Button
              variant="secondary"
              disabled={eliminando}
              onClick={() => setConfirmandoBajaDetalle(null)}
            >
              Cancelar
            </Button>
            <Button
              variant="danger"
              disabled={eliminando}
              onClick={handleConfirmarEliminar}
            >
              {eliminando ? "Eliminando..." : "Eliminar"}
            </Button>
          </div>
        }
      >
        {confirmandoBajaDetalle &&
          renderTablaOpcionesDetalle(confirmandoBajaDetalle, true)}
      </DetailModal>

      {/* Modales de feedback */}
      <FeedbackModal
        open={modalFeedback.open}
        variant={modalFeedback.variant}
        title={modalFeedback.title}
        message={
          modalFeedback.detalles && modalFeedback.detalles.length > 1 ? (
            <div className="space-y-2">
              <p>{modalFeedback.message}</p>
              <ul className="list-disc pl-5 text-[14px] text-[var(--estado-error-fuerte)]">
                {modalFeedback.detalles.map((item) => (
                  <li key={item}>{item}</li>
                ))}
              </ul>
            </div>
          ) : (
            modalFeedback.message
          )
        }
        onClose={() => setModalFeedback((prev) => ({ ...prev, open: false }))}
      />
    </div>
  );
}
