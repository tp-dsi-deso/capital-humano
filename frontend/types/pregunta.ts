/**
 * DTOs y tipos del dominio para la gestión del banco de preguntas.
 * Alineados 1:1 con los Java records y enums del backend `capital-humano`:
 * - EstadoUsoPregunta.java
 * - MotivoFalloPregunta.java
 * - CompetenciaCatalogoDTO.java
 * - FactorCatalogoDTO.java
 * - OpcionPonderadaDTO.java
 * - PreguntaBusquedaDTO.java
 * - PreguntaDetalleDTO.java
 * - PreguntaAltaDTO.java
 * - PreguntaModificacionDTO.java
 * - OpcionPonderadaGeneracionIAResponseDTO.java
 * - PreguntaGeneracionIARequestDTO.java
 * - PreguntaGeneracionIAResponseDTO.java
 */

export type EstadoUsoPregunta = "LIBRE" | "EN_CURSO" | "BLOQUEADA";

export type MotivoFalloPregunta =
  | "NOMBRE_DUPLICADO"
  | "ENUNCIADO_DUPLICADO"
  | "NOMBRE_Y_ENUNCIADO_DUPLICADOS";

export interface CompetenciaCatalogoDTO {
  id: number;
  nombre: string;
}

export interface FactorCatalogoDTO {
  id: number;
  competenciaId: number;
  nombre: string;
}

export interface OpcionPonderadaDTO {
  orden: number;
  descripcion: string;
  ponderacion: number;
}

export interface PreguntaBusquedaDTO {
  id: number;
  nombreCompetencia: string;
  nombreFactor: string;
  nombrePregunta: string;
  enunciado: string;
  estadoUso: EstadoUsoPregunta;
  editable: boolean;
}

export interface PreguntaDetalleDTO {
  id: number;
  competenciaId: number;
  nombreCompetencia: string;
  factorId: number;
  nombreFactor: string;
  nombrePregunta: string;
  enunciado: string;
  descripcion: string | null;
  estadoUso: EstadoUsoPregunta;
  editable: boolean;
  opciones: OpcionPonderadaDTO[];
}

export interface PreguntaAltaDTO {
  factorId: number;
  nombre: string;
  enunciado: string;
  descripcion: string | null;
  opciones: OpcionPonderadaDTO[];
}

export interface PreguntaModificacionDTO {
  nombre: string;
  enunciado: string;
  descripcion: string | null;
  opciones: OpcionPonderadaDTO[];
}

export interface CriteriosBusquedaPregunta {
  competencia: string;
  factor: string;
  nombre: string;
  estados: EstadoUsoPregunta[];
}

export interface PreguntaGeneracionIARequestDTO {
  competenciaId: number;
  factorId: number;
}

export type OpcionPonderadaGeneracionIAResponseDTO = OpcionPonderadaDTO;

export interface PreguntaGeneracionIAResponseDTO {
  competenciaId: number;
  factorId: number;
  nombre: string;
  enunciado: string;
  descripcion: string | null;
  opciones: OpcionPonderadaGeneracionIAResponseDTO[];
}
