"use client";

import React, { useMemo, useState } from "react";
import {
  Button,
  Card,
  ChevronDownSmallIcon,
  DetailModal,
  FeedbackModal,
  FileExcelIcon,
  FilePdfIcon,
  Pagination,
  SortArrowsIcon,
} from "@/components/ui";
import { ApiNegocioError } from "@/lib/apiClient";
import {
  exportarClavesEvaluacionArchivo,
  generarEvaluacion,
} from "@/services/evaluacionService";
import { descargarBlobEnNavegador } from "@/services/ordenMeritoService";
import type {
  CandidatoBusquedaDTO,
  EvaluacionGeneradaDTO,
  PuestoDetalleDTO,
  SortDirection,
} from "@/types/evaluacion";
import type { FormatoExportacion } from "@/types/ordenMerito";

type ConfirmSortColumn = "id" | "apellido" | "nombre" | "nroDocumento";

/** Cantidad de preguntas sorteadas por cada factor evaluable (regla CU 025). */
const PREGUNTAS_POR_FACTOR = 2;

export interface PantallaConfirmacionProps {
  candidatosAEvaluar: CandidatoBusquedaDTO[];
  detallePuesto: PuestoDetalleDTO;
  onAtras: () => void;
  onSolicitarCancelar: () => void;
  onEvaluacionFinalizada: () => void;
}

export function PantallaConfirmacionEvaluacion({
  candidatosAEvaluar,
  detallePuesto,
  onAtras,
  onSolicitarCancelar,
  onEvaluacionFinalizada,
}: PantallaConfirmacionProps) {
  const [verCompetencias, setVerCompetencias] = useState(false);

  // Ordenamiento y paginación grilla final de candidatos
  const [sortCol, setSortCol] = useState<ConfirmSortColumn>("id");
  const [sortDir, setSortDir] = useState<SortDirection>("asc");
  const [pageSize, setPageSize] = useState<number>(10);
  const [currentPage, setCurrentPage] = useState<number>(1);

  // Estado de generación (Fase 3)
  const [guardando, setGuardando] = useState(false);
  const [resumenGenerado, setResumenGenerado] =
    useState<EvaluacionGeneradaDTO | null>(null);
  const [exportando, setExportando] = useState<FormatoExportacion | null>(null);
  const [estadoExportacion, setEstadoExportacion] = useState<{
    variant: "success" | "error";
    message: string;
  } | null>(null);
  const [errorModal, setErrorModal] = useState<{
    mensaje: string;
    detalles?: string[];
  } | null>(null);

  const totalFactoresEvaluables = useMemo(
    () =>
      detallePuesto.competencias.reduce(
        (acc, comp) => acc + comp.factores.filter((f) => f.evaluable).length,
        0
      ),
    [detallePuesto]
  );

  const totalFactoresExcluidos = useMemo(
    () =>
      detallePuesto.competencias.reduce(
        (acc, comp) => acc + comp.factores.filter((f) => !f.evaluable).length,
        0
      ),
    [detallePuesto]
  );

  const totalPreguntas = totalFactoresEvaluables * PREGUNTAS_POR_FACTOR;

  const candidatosOrdenados = useMemo(() => {
    const list = [...candidatosAEvaluar];
    list.sort((a, b) => {
      let cmp = 0;
      if (sortCol === "id") {
        cmp = a.id - b.id;
      } else if (sortCol === "apellido") {
        cmp = a.apellido.localeCompare(b.apellido, "es");
      } else if (sortCol === "nombre") {
        cmp = a.nombre.localeCompare(b.nombre, "es");
      } else {
        cmp = a.nroDocumento.localeCompare(b.nroDocumento, "es");
      }
      return sortDir === "asc" ? cmp : -cmp;
    });
    return list;
  }, [candidatosAEvaluar, sortCol, sortDir]);

  const candidatosPaginados = useMemo(() => {
    const start = (currentPage - 1) * pageSize;
    return candidatosOrdenados.slice(start, start + pageSize);
  }, [candidatosOrdenados, currentPage, pageSize]);

  const handleSort = (col: ConfirmSortColumn) => {
    if (sortCol === col) {
      setSortDir((d) => (d === "asc" ? "desc" : "asc"));
    } else {
      setSortCol(col);
      setSortDir("asc");
    }
  };

  // Paso 12: Presionar Finalizar -> POST /evaluaciones
  const presionarFinalizar = async () => {
    setGuardando(true);
    try {
      const resumen = await generarEvaluacion({
        puestoId: detallePuesto.id,
        candidatosIds: candidatosAEvaluar.map((c) => c.id),
      });
      setEstadoExportacion(null);
      setResumenGenerado(resumen);
    } catch (err) {
      if (err instanceof ApiNegocioError) {
        setErrorModal({
          mensaje: err.message,
          detalles: err.detalles ?? err.errores,
        });
      } else {
        setErrorModal({
          mensaje:
            err instanceof Error
              ? err.message
              : "Ocurrió un error al generar la evaluación. Por favor, intente nuevamente.",
        });
      }
    } finally {
      setGuardando(false);
    }
  };

  const handleExportarClaves = async (formato: FormatoExportacion) => {
    if (!resumenGenerado) return;
    setExportando(formato);
    try {
      const { blob, nombreArchivo } = await exportarClavesEvaluacionArchivo(
        resumenGenerado.id,
        formato
      );
      descargarBlobEnNavegador(blob, nombreArchivo);
      setEstadoExportacion({
        variant: "success",
        message: `Se generó y descargó correctamente el archivo "${nombreArchivo}".`,
      });
    } catch (err) {
      setEstadoExportacion({
        variant: "error",
        message:
          err instanceof Error
            ? err.message
            : "Ocurrió un error al generar el archivo solicitado.",
      });
    } finally {
      setExportando(null);
    }
  };

  const cerrarResumenYFinalizar = () => {
    setEstadoExportacion(null);
    setResumenGenerado(null);
    onEvaluacionFinalizada();
  };

  const renderSortHeader = (label: string, col: ConfirmSortColumn) => (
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
      {/* Tarjeta 1: Confirmar lista */}
      <Card>
        <h2 className="titulo-h3 text-[var(--texto-primario)] mb-3">
          Confirmar lista
        </h2>

        <div className="flex flex-col gap-2 text-[15px]">
          <p className="text-[var(--texto-primario)]">
            Puesto seleccionado:{" "}
            <span className="font-semibold text-[var(--brand-primario-fuerte)]">
              {detallePuesto.nombre}
            </span>{" "}
            <span>({detallePuesto.empresa.nombre})</span>
          </p>

          <div className="flex flex-wrap items-center justify-between gap-2">
            <p className="text-[var(--texto-primario)]">
              Competencias a evaluar:{" "}
              <span className="font-medium">
                {detallePuesto.competencias.length}{" "}
                {detallePuesto.competencias.length === 1
                  ? "competencia"
                  : "competencias"}
              </span>
              ,{" "}
              <span className="font-medium">
                {totalFactoresEvaluables}{" "}
                {totalFactoresEvaluables === 1 ? "factor" : "factores"}
              </span>{" "}
              y{" "}
              <span className="font-medium">
                {totalPreguntas}{" "}
                {totalPreguntas === 1 ? "pregunta" : "preguntas"}
              </span>
            </p>

            <button
              type="button"
              onClick={() => setVerCompetencias(true)}
              className="inline-flex items-center gap-1.5 text-[14px] font-medium text-[var(--link-fondo-claro)] hover:underline cursor-pointer"
            >
              <span>Ver lista</span>
              <ChevronDownSmallIcon size={10} />
            </button>
          </div>
        </div>
      </Card>

      {/* Tarjeta 2: Candidatos a ser evaluados */}
      <Card>
        <h2 className="titulo-h3 text-[var(--texto-primario)] mb-4">
          Candidatos a ser evaluados ({candidatosAEvaluar.length})
        </h2>

        <div className="overflow-x-auto">
          <div className="min-w-[640px]">
            <div className="grid grid-cols-[90px_1.3fr_1.3fr_0.9fr_1.2fr] items-center border-b-2 border-[var(--brand-primario-fuerte)] pb-2.5 px-2">
              <div>{renderSortHeader("N°", "id")}</div>
              <div>{renderSortHeader("Apellido", "apellido")}</div>
              <div>{renderSortHeader("Nombre", "nombre")}</div>
              <div className="font-medium text-[15px] text-[var(--texto-primario)]">
                Tipo
              </div>
              <div>{renderSortHeader("Documento", "nroDocumento")}</div>
            </div>

            <div className="divide-y divide-[#9FA3B0]/70">
              {candidatosPaginados.map((c) => (
                <div
                  key={c.id}
                  className="grid grid-cols-[90px_1.3fr_1.3fr_0.9fr_1.2fr] items-center px-2 py-3 text-[14px] text-[var(--texto-primario)] hover:bg-white/60 transition-colors"
                >
                  <div className="tabular-nums">{c.id}</div>
                  <div className="truncate pr-2">{c.apellido}</div>
                  <div className="truncate pr-2">{c.nombre}</div>
                  <div>{c.tipoDocumento}</div>
                  <div className="tabular-nums">{c.nroDocumento}</div>
                </div>
              ))}
            </div>
          </div>
        </div>

        <div className="mt-3 pt-2 border-t border-[#D9D9D9]">
          <Pagination
            pageSize={pageSize}
            onPageSizeChange={(size) => {
              setPageSize(size);
              setCurrentPage(1);
            }}
            totalItems={candidatosOrdenados.length}
            currentPage={currentPage}
            onPageChange={setCurrentPage}
          />
        </div>
      </Card>

      {/* Barra inferior de acciones: Atrás | Cancelar + Finalizar */}
      <Card className="py-4">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <Button variant="secondary" onClick={onAtras} disabled={guardando}>
            Atrás
          </Button>

          <div className="flex items-center gap-3">
            <Button
              variant="danger"
              onClick={onSolicitarCancelar}
              disabled={guardando}
            >
              Cancelar
            </Button>
            <Button
              variant="success"
              onClick={presionarFinalizar}
              disabled={guardando}
            >
              {guardando ? "Generando..." : "Finalizar"}
            </Button>
          </div>
        </div>
      </Card>

      {/* Modal de éxito tras guardar evaluación */}
      <DetailModal
        open={Boolean(resumenGenerado)}
        title={
          resumenGenerado
            ? `Evaluación #${resumenGenerado.id} generada`
            : "Evaluación generada"
        }
        onClose={cerrarResumenYFinalizar}
        disableBackdropClose
        headerContent={
          resumenGenerado && (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-[14px]">
              <div>
                <span className="font-bold text-[var(--texto-primario)]">
                  Puesto:{" "}
                </span>
                <span className="text-[var(--texto-primario)]">
                  {resumenGenerado.puesto.nombre}
                </span>
              </div>
              <div>
                <span className="font-bold text-[var(--texto-primario)]">
                  Empresa:{" "}
                </span>
                <span className="text-[var(--texto-primario)]">
                  {resumenGenerado.puesto.empresa.nombre}
                </span>
              </div>
            </div>
          )
        }
        summaryFooter={
          resumenGenerado && (
            <span>
              Total: {resumenGenerado.cantidadCandidatos}{" "}
              {resumenGenerado.cantidadCandidatos === 1
                ? "cuestionario creado en estado Activo"
                : "cuestionarios creados en estado Activo"}
            </span>
          )
        }
        footerNote={
          estadoExportacion?.message ??
          "La evaluación y sus cuestionarios se guardaron correctamente. Puede exportar el listado de claves en Excel o PDF antes de finalizar."
        }
        footerNoteVariant={estadoExportacion?.variant ?? "success"}
        actions={
          <div className="w-full flex flex-wrap items-center justify-between gap-3">
            <div className="flex flex-wrap items-center gap-2.5">
              <Button
                variant="success"
                leftIcon={<FileExcelIcon size={17} />}
                disabled={exportando !== null}
                onClick={() => void handleExportarClaves("EXCEL")}
              >
                {exportando === "EXCEL"
                  ? "Generando Excel..."
                  : "Exportar Excel"}
              </Button>
              <Button
                variant="primary"
                leftIcon={<FilePdfIcon size={17} />}
                disabled={exportando !== null}
                onClick={() => void handleExportarClaves("PDF")}
              >
                {exportando === "PDF" ? "Generando PDF..." : "Exportar PDF"}
              </Button>
            </div>

            <Button
              variant="secondary"
              disabled={exportando !== null}
              onClick={cerrarResumenYFinalizar}
            >
              Finalizar y volver al inicio
            </Button>
          </div>
        }
      >
        {resumenGenerado && (
          <div className="overflow-x-auto">
            <table className="w-full min-w-[520px] border-collapse text-left text-[14px]">
              <thead className="sticky top-0 z-10 bg-[var(--superficie-secundaria)]">
                <tr className="border-b-2 border-[var(--brand-primario-fuerte)] text-[var(--texto-primario)]">
                  <th className="py-2.5 pr-2 font-semibold w-[70px]">N°</th>
                  <th className="py-2.5 px-2 font-semibold">
                    Apellido y Nombre
                  </th>
                  <th className="py-2.5 px-2 font-semibold">Documento</th>
                  <th className="py-2.5 pl-2 font-semibold text-right">
                    Clave de ingreso
                  </th>
                </tr>
              </thead>
              <tbody className="divide-y divide-[#9FA3B0]/55">
                {resumenGenerado.cuestionarios.map((q) => (
                  <tr
                    key={q.id}
                    className="hover:bg-white/70 transition-colors"
                  >
                    <td className="py-2.5 pr-2 tabular-nums text-[var(--texto-primario)]">
                      {q.candidato.id}
                    </td>
                    <td className="py-2.5 px-2 font-medium text-[var(--texto-primario)]">
                      {q.candidato.apellido}, {q.candidato.nombre}
                    </td>
                    <td className="py-2.5 px-2 tabular-nums text-[var(--texto-secundario)]">
                      {q.candidato.tipoDocumento} {q.candidato.nroDocumento}
                    </td>
                    <td className="py-2.5 pl-2 text-right">
                      <div className="font-mono font-bold tracking-wider text-[var(--brand-primario-fuerte)]">
                        {q.claveIngreso}
                      </div>
                      <div className="text-[11.5px] text-[var(--texto-secundario)] tabular-nums">
                        Cuestionario #{q.id}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </DetailModal>

      {/* Modal de detalle: Competencias y factores a evaluar ("Ver lista") */}
      <DetailModal
        open={verCompetencias}
        title={`Competencias a evaluar — ${detallePuesto.nombre}`}
        onClose={() => setVerCompetencias(false)}
        headerContent={
          <div className="grid grid-cols-1 sm:grid-cols-2 gap-3 text-[14px]">
            <div>
              <span className="font-bold text-[var(--texto-primario)]">
                Puesto:{" "}
              </span>
              <span className="text-[var(--texto-primario)]">
                {detallePuesto.nombre}
              </span>
            </div>
            <div>
              <span className="font-bold text-[var(--texto-primario)]">
                Empresa:{" "}
              </span>
              <span className="text-[var(--texto-primario)]">
                {detallePuesto.empresa.nombre}
              </span>
            </div>
          </div>
        }
        summaryFooter={
          <span className="flex flex-wrap items-center justify-end gap-x-1.5">
            <span>
              Total: {detallePuesto.competencias.length}{" "}
              {detallePuesto.competencias.length === 1
                ? "competencia"
                : "competencias"}{" "}
              · {totalFactoresEvaluables}{" "}
              {totalFactoresEvaluables === 1 ? "factor" : "factores"} ·{" "}
              {totalPreguntas}{" "}
              {totalPreguntas === 1 ? "pregunta" : "preguntas"}
            </span>
            {totalFactoresExcluidos > 0 && (
              <span className="text-[var(--estado-advertencia-fuerte)]">
                · {totalFactoresExcluidos}{" "}
                {totalFactoresExcluidos === 1
                  ? "factor excluido"
                  : "factores excluidos"}
              </span>
            )}
          </span>
        }
      >
        <div className="overflow-x-auto">
          <table className="w-full min-w-[500px] border-collapse text-left text-[14px]">
            <thead className="sticky top-0 z-10 bg-[var(--superficie-secundaria)]">
              <tr className="border-b-2 border-[var(--brand-primario-fuerte)] text-[var(--texto-primario)]">
                <th className="py-2.5 pr-2 font-semibold w-[44px]">N°</th>
                <th className="py-2.5 px-2 font-semibold">
                  Competencia y factores
                </th>
                <th className="py-2.5 pl-2 font-semibold text-right w-[115px]">
                  Ponderación
                </th>
              </tr>
            </thead>
            <tbody className="divide-y divide-[#9FA3B0]/55">
              {detallePuesto.competencias.map((comp, idx) => (
                <tr
                  key={comp.id}
                  className="align-top hover:bg-white/60 transition-colors"
                >
                  <td className="py-3 pr-2 tabular-nums text-[var(--texto-primario)]">
                    {idx + 1}
                  </td>
                  <td className="py-3 px-2">
                    <p className="font-semibold text-[var(--brand-primario-fuerte)]">
                      {comp.nombre}
                    </p>
                    <ul className="mt-1.5 flex flex-wrap gap-1.5">
                      {comp.factores.map((f) => (
                        <li
                          key={f.id}
                          className={
                            f.evaluable
                              ? "rounded border border-[#C9CBD3] bg-white px-2.5 py-0.5 text-[12px] text-[var(--texto-primario)]"
                              : "rounded border border-[var(--borde-advertencia)] bg-[var(--superficie-advertencia-sutil)] px-2.5 py-0.5 text-[12px] text-[var(--estado-advertencia-fuerte)]"
                          }
                        >
                          {f.nombre}{" "}
                          <span className="opacity-80">
                            · {f.cantidadPreguntasDisponibles} preg.
                            {!f.evaluable ? " (excluido)" : ""}
                          </span>
                        </li>
                      ))}
                    </ul>
                  </td>
                  <td className="py-3 pl-2 text-right tabular-nums font-medium text-[var(--texto-primario)]">
                    {comp.puntajeMinimo} / 10
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </DetailModal>

      <FeedbackModal
        open={Boolean(errorModal)}
        variant="error"
        title="No se pudo generar la evaluación"
        message={
          errorModal ? (
            <div className="space-y-2">
              <p>{errorModal.mensaje}</p>
              {errorModal.detalles && errorModal.detalles.length > 0 && (
                <ul className="list-disc pl-5 font-semibold text-[var(--estado-error-fuerte)]">
                  {errorModal.detalles.map((item) => (
                    <li key={item}>{item}</li>
                  ))}
                </ul>
              )}
            </div>
          ) : (
            ""
          )
        }
        onClose={() => setErrorModal(null)}
      />
    </div>
  );
}
