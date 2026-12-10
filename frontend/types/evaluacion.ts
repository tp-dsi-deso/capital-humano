/**
 * DTOs y tipos del dominio para el Caso de Uso 025 (Evaluar candidatos).
 * Alineados 1:1 con los Java records y enums del backend `capital-humano`:
 * - EstadoDisponibilidadCandidato.java
 * - CandidatoBusquedaDTO.java
 * - EmpresaDTO.java
 * - PuestoBusquedaDTO.java
 * - FactorEvaluacionDTO.java
 * - CompetenciaEvaluacionDTO.java
 * - PuestoDetalleDTO.java
 * - EvaluacionAltaDTO.java
 * - CuestionarioGeneradoDTO.java
 * - EvaluacionGeneradaDTO.java
 */

export type EstadoDisponibilidadCandidato = "DISPONIBLE" | "BLOQUEADO";
import type { EstadoCuestionario } from "@/types/cuestionario";

export type EstadoCompetenciaEvaluacion =
  | "HABILITADO"
  | "HABILITADO_PARCIAL"
  | "INHABILITADO";

export interface CandidatoBusquedaDTO {
  id: number;
  nombre: string;
  apellido: string;
  tipoDocumento: string;
  nroDocumento: string;
  evaluable: boolean;
}

export interface EmpresaDTO {
  id: number;
  nombre: string;
}

export interface PuestoBusquedaDTO {
  id: number;
  nombre: string;
  empresa: EmpresaDTO;
}

export interface FactorEvaluacionDTO {
  id: number;
  nombre: string;
  cantidadPreguntasDisponibles: number;
  evaluable: boolean;
}

export interface CompetenciaEvaluacionDTO {
  id: number;
  nombre: string;
  puntajeMinimo: number;
  evaluable: boolean;
  factores: FactorEvaluacionDTO[];
}

export interface PuestoDetalleDTO {
  id: number;
  nombre: string;
  descripcion: string | null;
  empresa: EmpresaDTO;
  competencias: CompetenciaEvaluacionDTO[];
  evaluable: boolean;
}

export interface EvaluacionAltaDTO {
  puestoId: number;
  candidatosNros: number[];
}

export interface CuestionarioGeneradoDTO {
  id: number;
  claveIngreso: string;
  candidato: CandidatoBusquedaDTO;
}

export interface EvaluacionGeneradaDTO {
  id: number;
  fechaCreacion: string;
  puesto: PuestoBusquedaDTO;
  cantidadCandidatos: number;
  cuestionarios: CuestionarioGeneradoDTO[];
}

export interface CriteriosBusquedaCandidato {
  nombre: string;
  apellido: string;
  nroCandidato: string;
  estados: EstadoDisponibilidadCandidato[];
}

export interface ConsultorActivo {
  idLdap: string;
  nombreCompleto: string;
  rol: string;
}

export interface CandidatoEstadoEvaluacionResponseDTO {
  nroCandidato: number;
  nombre: string;
  apellido: string;
  estado: EstadoCuestionario;
}

export interface UltimaEvaluacionConsultorResponseDTO {
  evaluacionId: number;
  puestoId: number;
  puestoNombre: string;
  empresaNombre: string;
  fechaCreacion: string;
  cantidadCompletos: number;
  cantidadTotal: number;
  candidatos: CandidatoEstadoEvaluacionResponseDTO[];
}
