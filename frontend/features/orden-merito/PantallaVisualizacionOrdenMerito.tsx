"use client";

import React, { useMemo, useState } from "react";
import {
  AlertCircleIcon,
  AwardIcon,
  Button,
  Card,
  EyeIcon,
  FeedbackModal,
  FileExcelIcon,
  FilePdfIcon,
  FilterChip,
  PrinterIcon,
  Tooltip,
  type FeedbackModalVariant,
} from "@/components/ui";
import { descargarBlobEnNavegador } from "@/lib/fileDownload";
import {
  exportarOrdenMeritoArchivo,
  obtenerDetalleCandidatoOrdenMerito,
} from "@/services/ordenMeritoService";
import type {
  DetalleCandidatoEvaluacionesDTO,
  FormatoExportacion,
  OrdenMeritoDTO,
} from "@/types/ordenMerito";
import { ModalDetalleCandidatoOrdenMerito } from "./ModalDetalleCandidatoOrdenMerito";
import { formatearFechaHoraOM, formatearPuntaje } from "./ordenMeritoUtils";

type FiltroNoApto = "NO_ALCANZA_MINIMO" | "INCOMPLETOS";

export interface PantallaVisualizacionOrdenMeritoProps {
  puestoId: number;
  evaluacionesIds: number[];
  ordenMerito: OrdenMeritoDTO;
  onCambiarEvaluaciones: () => void;
  onNuevaConsulta: () => void;
  onFinalizar: () => void;
}

/**
 * Paso 3 (CU 28): Visualización del Orden de Mérito (Aptos y No Aptos),
 * inspección individual de candidatos y exportación PDF / Excel / Imprimir
 * conectada al patrón Bridge del backend.
 */
export function PantallaVisualizacionOrdenMerito({
  puestoId,
  evaluacionesIds,
  ordenMerito,
  onCambiarEvaluaciones,
  onNuevaConsulta,
  onFinalizar,
}: PantallaVisualizacionOrdenMeritoProps) {
  const [exportando, setExportando] = useState<
    "PDF" | "EXCEL" | "IMPRIMIR" | null
  >(null);
  const [feedbackModal, setFeedbackModal] = useState<{
    variant: FeedbackModalVariant;
    title: string;
    message: string;
  } | null>(null);

  // Filtro por píldoras dentro de No Aptos
  const [filtrosNoApto, setFiltrosNoApto] = useState<FiltroNoApto[]>([]);

  // Modal de detalle individual
  const [detalleAbierto, setDetalleAbierto] = useState(false);
  const [cargandoDetalle, setCargandoDetalle] = useState(false);
  const [errorDetalle, setErrorDetalle] = useState<string | null>(null);
  const [detalleCandidato, setDetalleCandidato] =
    useState<DetalleCandidatoEvaluacionesDTO | null>(null);

  const noAptosFiltrados = useMemo(() => {
    if (filtrosNoApto.length === 0 || filtrosNoApto.length === 2) {
      return ordenMerito.candidatosNoAptos;
    }
    const soloMinimo = filtrosNoApto.includes("NO_ALCANZA_MINIMO");
    return ordenMerito.candidatosNoAptos.filter((c) =>
      soloMinimo ? c.puntajeTotal !== null : c.puntajeTotal === null,
    );
  }, [ordenMerito.candidatosNoAptos, filtrosNoApto]);

  const toggleFiltroNoApto = (filtro: FiltroNoApto) => {
    setFiltrosNoApto((prev) =>
      prev.includes(filtro)
        ? prev.filter((item) => item !== filtro)
        : [...prev, filtro],
    );
  };

  const abrirDetalleCandidato = async (nroCandidato: number) => {
    setDetalleAbierto(true);
    setCargandoDetalle(true);
    setErrorDetalle(null);
    setDetalleCandidato(null);
    try {
      const data = await obtenerDetalleCandidatoOrdenMerito(
        nroCandidato,
        evaluacionesIds,
      );
      setDetalleCandidato(data);
    } catch (err) {
      setErrorDetalle(
        err instanceof Error
          ? err.message
          : "No se pudo obtener el detalle del candidato.",
      );
    } finally {
      setCargandoDetalle(false);
    }
  };

  const handleExportar = async (formato: FormatoExportacion) => {
    setExportando(formato);
    try {
      const { blob, nombreArchivo } = await exportarOrdenMeritoArchivo(
        puestoId,
        evaluacionesIds,
        formato,
      );
      descargarBlobEnNavegador(blob, nombreArchivo);
      setFeedbackModal({
        variant: "success",
        title:
          formato === "EXCEL"
            ? "Exportación a Excel completada"
            : "Exportación a PDF completada",
        message: `Se generó y descargó correctamente el archivo "${nombreArchivo}".`,
      });
    } catch (err) {
      setFeedbackModal({
        variant: "error",
        title: "No se pudo exportar el reporte",
        message:
          err instanceof Error
            ? err.message
            : "Ocurrió un error al generar el archivo solicitado.",
      });
    } finally {
      setExportando(null);
    }
  };

  const handleImprimir = async () => {
    setExportando("IMPRIMIR");
    try {
      const { blob, nombreArchivo } = await exportarOrdenMeritoArchivo(
        puestoId,
        evaluacionesIds,
        "PDF",
      );
      const pdfUrl = URL.createObjectURL(blob);
      const ventana = window.open(pdfUrl, "_blank", "noopener,noreferrer");
      if (!ventana) {
        // Fallback si el navegador bloqueó el popup: descarga el PDF igualmente
        descargarBlobEnNavegador(blob, nombreArchivo);
      }
      window.setTimeout(() => URL.revokeObjectURL(pdfUrl), 60_000);

      setFeedbackModal({
        variant: "success",
        title: "Reporte listo para imprimir",
        message: ventana
          ? `Se generó el documento "${nombreArchivo}" y se abrió en una nueva pestaña para su impresión.`
          : `El navegador bloqueó la ventana emergente, por lo que se descargó "${nombreArchivo}" para que pueda imprimirlo.`,
      });
    } catch (err) {
      setFeedbackModal({
        variant: "error",
        title: "No se pudo preparar la impresión",
        message:
          err instanceof Error
            ? err.message
            : "Ocurrió un error al generar el PDF para imprimir.",
      });
    } finally {
      setExportando(null);
    }
  };

  return (
    <div className="flex flex-col gap-5">
      {/* Tarjeta 1: Resumen ejecutivo + Exportación Bridge (PDF / Excel / Imprimir) */}
      <Card>
        <div className="flex flex-col lg:flex-row lg:items-start lg:justify-between gap-5">
          <div className="space-y-2">
            <div className="flex items-center gap-2.5 text-[var(--brand-primario-fuerte)]">
              <AwardIcon size={22} className="shrink-0" />
              <h2 className="titulo-h2 text-[var(--brand-primario-fuerte)]">
                {ordenMerito.puestoNombre}
              </h2>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-2 gap-x-8 gap-y-1.5 text-[14.5px] text-[var(--texto-primario)]">
              <p>
                <strong className="font-semibold">Empresa: </strong>
                {ordenMerito.empresaNombre}
              </p>
              <p>
                <strong className="font-semibold">Fecha de emisión: </strong>
                <span className="tabular-nums">
                  {formatearFechaHoraOM(ordenMerito.fechaEmision)}
                </span>
              </p>
              <p>
                <strong className="font-semibold">Evaluaciones: </strong>
                {ordenMerito.evaluacionesConsideradas}
              </p>
              <p>
                <strong className="font-semibold">Consultor emisor: </strong>
                {ordenMerito.consultorEmisor}
              </p>
            </div>
          </div>

          {/* KPIs Aptos / No aptos */}
          <div className="flex items-stretch gap-3 shrink-0">
            <div className="min-w-[125px] rounded-[8px] border border-[var(--estado-exito-fuerte)]/45 bg-[var(--superficie-exito-sutil)] px-4 py-3 text-center">
              <p className="text-[12px] font-semibold uppercase tracking-wide text-[var(--estado-exito-fuerte)]">
                Aptos
              </p>
              <p className="text-[28px] font-bold leading-tight text-[var(--estado-exito-fuerte)] tabular-nums">
                {ordenMerito.totalAptos}
              </p>
            </div>
            <div className="min-w-[125px] rounded-[8px] border border-[var(--estado-error-fuerte)]/40 bg-[var(--superficie-error-sutil)] px-4 py-3 text-center">
              <p className="text-[12px] font-semibold uppercase tracking-wide text-[var(--estado-error-fuerte)]">
                No aptos
              </p>
              <p className="text-[28px] font-bold leading-tight text-[var(--estado-error-fuerte)] tabular-nums">
                {ordenMerito.totalNoAptos}
              </p>
            </div>
          </div>
        </div>

        {/* Barra de exportación (Patrón Bridge) */}
        <div className="mt-5 pt-4 border-t border-[var(--borde-suave)] flex flex-wrap items-center justify-between gap-3">
          <p className="text-[13.5px] text-[var(--texto-secundario)]">
            Exporte o imprima el listado oficial consolidado de candidatos aptos
            y no aptos.
          </p>

          <div className="flex flex-wrap items-center gap-2.5">
            <Button
              variant="success"
              leftIcon={<FileExcelIcon size={17} />}
              disabled={exportando !== null}
              onClick={() => void handleExportar("EXCEL")}
            >
              {exportando === "EXCEL" ? "Generando Excel..." : "Exportar Excel"}
            </Button>

            <Button
              variant="primary"
              leftIcon={<FilePdfIcon size={17} />}
              disabled={exportando !== null}
              onClick={() => void handleExportar("PDF")}
            >
              {exportando === "PDF" ? "Generando PDF..." : "Exportar PDF"}
            </Button>

            <Button
              variant="secondary"
              leftIcon={<PrinterIcon size={17} />}
              disabled={exportando !== null}
              onClick={() => void handleImprimir()}
            >
              {exportando === "IMPRIMIR" ? "Preparando..." : "Imprimir"}
            </Button>
          </div>
        </div>
      </Card>

      {/* Tarjeta 2: Candidatos Aptos (Orden de Mérito) */}
      <Card>
        <div className="flex flex-wrap items-center justify-between gap-2 mb-4">
          <div className="flex items-center gap-2.5">
            <AwardIcon
              size={20}
              className="text-[var(--estado-exito-fuerte)] shrink-0"
            />
            <h3 className="titulo-h3 text-[var(--texto-primario)]">
              Candidatos Aptos — Orden de Mérito ({ordenMerito.totalAptos})
            </h3>
          </div>
          <span className="text-[13px] text-[var(--texto-secundario)]">
            Ordenados por puntaje total descendente
          </span>
        </div>

        {ordenMerito.candidatosAptos.length === 0 ? (
          <div className="rounded-[6px] border border-[var(--borde-suave)] bg-white px-4 py-8 text-center text-[14.5px] text-[var(--texto-secundario)]">
            Ningún candidato alcanzó los puntajes mínimos en todas las
            evaluaciones seleccionadas.
          </div>
        ) : (
          <div className="overflow-x-auto">
            <div className="min-w-[680px]">
              <div className="grid grid-cols-[72px_84px_1.1fr_1.1fr_1.1fr_120px_70px] items-center border-b-2 border-[var(--estado-exito-fuerte)] pb-2.5 px-2 text-[14.5px] font-semibold text-[var(--texto-primario)]">
                <div>Pos.</div>
                <div>N°</div>
                <div>Documento</div>
                <div>Apellido</div>
                <div>Nombre</div>
                <div className="text-right">Puntaje</div>
                <div className="text-center">Detalle</div>
              </div>

              <div className="divide-y divide-[var(--borde-medio)]/65">
                {ordenMerito.candidatosAptos.map((cand, idx) => {
                  const pos = idx + 1;
                  return (
                    <div
                      key={cand.nroCandidato}
                      className="grid grid-cols-[72px_84px_1.1fr_1.1fr_1.1fr_120px_70px] items-center px-2 py-3 text-[14px] text-[var(--texto-primario)]"
                    >
                      <div>
                        <span
                          className={[
                            "inline-flex h-7 min-w-[34px] items-center justify-center rounded-full px-2 text-[13px] font-bold tabular-nums",
                            pos === 1
                              ? "bg-[var(--estado-exito-fuerte)] text-white"
                              : pos <= 3
                                ? "bg-[var(--superficie-exito-sutil)] text-[var(--estado-exito-fuerte)] border border-[var(--estado-exito-fuerte)]/40"
                                : "bg-[var(--superficie-sutil)] text-[var(--texto-primario)] border border-[var(--borde-suave)]",
                          ].join(" ")}
                        >
                          #{pos}
                        </span>
                      </div>

                      <div className="tabular-nums text-[var(--texto-secundario)]">
                        {cand.nroCandidato}
                      </div>

                      <div className="tabular-nums pr-2">
                        {cand.tipoDocumento} {cand.nroDocumento}
                      </div>

                      <div className="font-medium truncate pr-2">
                        {cand.apellido}
                      </div>

                      <div className="truncate pr-2">{cand.nombre}</div>

                      <div className="text-right font-bold text-[15px] text-[var(--estado-exito-fuerte)] tabular-nums">
                        {formatearPuntaje(cand.puntajeTotal)}
                      </div>

                      <div className="flex justify-center">
                        <Tooltip content="Ver detalle de evaluaciones">
                          <button
                            type="button"
                            aria-label={`Ver detalle de ${cand.apellido}, ${cand.nombre}`}
                            onClick={() =>
                              void abrirDetalleCandidato(cand.nroCandidato)
                            }
                            className="inline-flex h-8 w-8 items-center justify-center rounded-full text-[var(--brand-primario-fuerte)] hover:bg-[var(--superficie-marca-sutil)] transition-colors cursor-pointer"
                          >
                            <EyeIcon size={18} />
                          </button>
                        </Tooltip>
                      </div>
                    </div>
                  );
                })}
              </div>
            </div>
          </div>
        )}
      </Card>

      {/* Tarjeta 3: Candidatos No Aptos */}
      <Card>
        <div className="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div className="flex items-center gap-2.5">
            <AlertCircleIcon
              size={20}
              className="text-[var(--estado-error-fuerte)] shrink-0"
            />
            <h3 className="titulo-h3 text-[var(--texto-primario)]">
              Candidatos No Aptos ({noAptosFiltrados.length})
            </h3>
          </div>

          {ordenMerito.candidatosNoAptos.length > 0 && (
            <div className="flex flex-wrap items-center gap-2">
              <Tooltip content="Candidatos que completaron las evaluaciones pero no alcanzaron el mínimo requerido">
                <FilterChip
                  label="No alcanza mínimo"
                  selected={filtrosNoApto.includes("NO_ALCANZA_MINIMO")}
                  onToggle={() => toggleFiltroNoApto("NO_ALCANZA_MINIMO")}
                />
              </Tooltip>
              <Tooltip content="Candidatos con cuestionarios pendientes, en proceso, incompletos o sin contestar">
                <FilterChip
                  label="Incompletos"
                  selected={filtrosNoApto.includes("INCOMPLETOS")}
                  onToggle={() => toggleFiltroNoApto("INCOMPLETOS")}
                />
              </Tooltip>
            </div>
          )}
        </div>

        {noAptosFiltrados.length === 0 ? (
          <div className="rounded-[6px] border border-[var(--borde-suave)] bg-white px-4 py-8 text-center text-[14.5px] text-[var(--texto-secundario)]">
            {ordenMerito.candidatosNoAptos.length === 0
              ? "Todos los candidatos evaluados cumplieron los requisitos mínimos."
              : "No hay candidatos no aptos para el filtro seleccionado."}
          </div>
        ) : (
          <div className="overflow-x-auto">
            <div className="min-w-[780px]">
              <div className="grid grid-cols-[72px_130px_1fr_1fr_92px_2fr_68px] items-center border-b-2 border-[var(--estado-error-fuerte)] pb-2.5 px-2 text-[14.5px] font-semibold text-[var(--texto-primario)]">
                <div>N°</div>
                <div>Documento</div>
                <div>Apellido</div>
                <div>Nombre</div>
                <div className="text-right">Puntaje</div>
                <div className="pl-3">Motivo</div>
                <div className="text-center">Detalle</div>
              </div>

              <div className="divide-y divide-[var(--borde-medio)]/65">
                {noAptosFiltrados.map((cand) => (
                  <div
                    key={cand.nroCandidato}
                    className="grid grid-cols-[72px_130px_1fr_1fr_92px_2fr_68px] items-center px-2 py-3 text-[14px] text-[var(--texto-primario)]"
                  >
                    <div className="tabular-nums text-[var(--texto-secundario)]">
                      {cand.nroCandidato}
                    </div>

                    <div className="tabular-nums pr-2">
                      {cand.tipoDocumento} {cand.nroDocumento}
                    </div>

                    <div className="font-medium truncate pr-2">
                      {cand.apellido}
                    </div>

                    <div className="truncate pr-2">{cand.nombre}</div>

                    <div className="text-right font-semibold tabular-nums text-[var(--texto-secundario)]">
                      {formatearPuntaje(cand.puntajeTotal)}
                    </div>

                    <div className="pl-3 pr-2 text-[13px] leading-snug text-[var(--estado-error-fuerte)]">
                      {cand.motivo}
                    </div>

                    <div className="flex justify-center">
                      <Tooltip content="Ver estado de cuestionarios">
                        <button
                          type="button"
                          aria-label={`Ver detalle de ${cand.apellido}, ${cand.nombre}`}
                          onClick={() =>
                            void abrirDetalleCandidato(cand.nroCandidato)
                          }
                          className="inline-flex h-8 w-8 items-center justify-center rounded-full text-[var(--brand-primario-fuerte)] hover:bg-[var(--superficie-marca-sutil)] transition-colors cursor-pointer"
                        >
                          <EyeIcon size={18} />
                        </button>
                      </Tooltip>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          </div>
        )}
      </Card>

      {/* Barra inferior */}
      <Card className="py-4">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <Button variant="secondary" onClick={onCambiarEvaluaciones}>
            Cambiar evaluaciones
          </Button>

          <div className="flex flex-wrap items-center gap-3">
            <Button variant="secondary" onClick={onNuevaConsulta}>
              Nueva consulta
            </Button>
            <Button variant="primary" onClick={onFinalizar}>
              Finalizar
            </Button>
          </div>
        </div>
      </Card>

      {/* Modal de detalle individual */}
      <ModalDetalleCandidatoOrdenMerito
        open={detalleAbierto}
        cargando={cargandoDetalle}
        error={errorDetalle}
        detalle={detalleCandidato}
        onClose={() => setDetalleAbierto(false)}
      />

      {/* Modal de confirmación / error de exportación o impresión */}
      <FeedbackModal
        open={Boolean(feedbackModal)}
        variant={feedbackModal?.variant ?? "info"}
        title={feedbackModal?.title ?? ""}
        message={feedbackModal?.message ?? ""}
        onClose={() => setFeedbackModal(null)}
      />
    </div>
  );
}
