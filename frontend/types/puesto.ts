/**
 * DTOs y tipos del dominio para la gestión de puestos.
 * Alineados 1:1 con los Java records del backend `capital-humano`:
 * - EmpresaResponseDTO.java
 * - PuestoCompetenciaAltaRequestDTO.java
 * - PuestoAltaRequestDTO.java
 * - PuestoCompetenciaAltaResponseDTO.java
 * - PuestoAltaResponseDTO.java
 */

export interface EmpresaResponseDTO {
  id: number;
  nombre: string;
}

export interface PuestoCompetenciaAltaRequestDTO {
  competenciaId: number;
  puntajeMinimo: number;
}

export interface PuestoAltaRequestDTO {
  nombre: string;
  descripcion: string;
  empresaId: number;
  competencias: PuestoCompetenciaAltaRequestDTO[];
}

export interface PuestoCompetenciaAltaResponseDTO {
  competenciaId: number;
  nombreCompetencia: string;
  puntajeMinimo: number;
}

export interface PuestoAltaResponseDTO {
  id: number;
  nombre: string;
  descripcion: string;
  empresa: EmpresaResponseDTO;
  competencias: PuestoCompetenciaAltaResponseDTO[];
}
