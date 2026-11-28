/**
 * DTOs y tipos del dominio para el flujo de Emisión de Orden de Mérito (CU 28).
 * Alineados 1:1 con los Java records del backend `capital-humano`:
 * - PuestoOrdenMeritoDTO.java
 * - EvaluacionResumenDTO.java
 * - OrdenMeritoDTO.java
 * - CandidatoAptoDTO.java
 * - CandidatoNoAptoDTO.java
 * - DetalleCandidatoEvaluacionesDTO.java
 * - CandidatoEvaluacionItemDTO.java
 * - FormatoExportacion.java
 */

export type FormatoExportacion = "PDF" | "EXCEL";

export type FiltroEvaluacionPuesto = "CON_EVALUACIONES" | "SIN_EVALUACIONES";

export interface PuestoOrdenMeritoDTO {
  codigo: number;
  nombre: string;
  empresa: string;
  cantidadCandidatos: number;
  cantidadEvaluaciones: number;
  cantidadEvaluacionesCompletas: number;
}

export interface EvaluacionResumenDTO {
  codigo: number;
  descripcion: string;
  fechaCreacion: string;
  cantidadCandidatos: number;
  cantidadCompletos: number;
}

export interface CandidatoAptoDTO {
  nroCandidato: number;
  tipoDocumento: string;
  nroDocumento: string;
  apellido: string;
  nombre: string;
  puntajeTotal: number;
}

export interface CandidatoNoAptoDTO {
  nroCandidato: number;
  tipoDocumento: string;
  nroDocumento: string;
  apellido: string;
  nombre: string;
  motivo: string;
  puntajeTotal: number | null;
  tieneCuestionariosCompletos: boolean;
}

export interface OrdenMeritoDTO {
  puestoNombre: string;
  empresaNombre: string;
  evaluacionesConsideradas: string;
  fechaEmision: string;
  consultorEmisor: string;
  totalAptos: number;
  totalNoAptos: number;
  candidatosAptos: CandidatoAptoDTO[];
  candidatosNoAptos: CandidatoNoAptoDTO[];
}

export interface CandidatoEvaluacionItemDTO {
  codigoEvaluacion: number;
  nombreEvaluacion: string;
  puntajeObtenido: number | null;
  estadoCuestionario: string;
  fechaInicio: string | null;
  fechaFin: string | null;
  fechaUltimoAcceso: string | null;
  cantidadAccesos: number;
}

export interface DetalleCandidatoEvaluacionesDTO {
  nroCandidato: number;
  nombreCompleto: string;
  tipoDocumento: string;
  nroDocumento: string;
  puntajeTotal: number | null;
  evaluaciones: CandidatoEvaluacionItemDTO[];
}

export interface CriteriosBusquedaPuestoOM {
  codigo: string;
  nombre: string;
  empresa: string;
  estadosEvaluacion: FiltroEvaluacionPuesto[];
}
