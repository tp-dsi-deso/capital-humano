/**
 * DTOs y tipos del dominio para la gestión de competencias y factores.
 * Alineados 1:1 con los Java records del backend `capital-humano`:
 * - FactorAltaRequestDTO.java
 * - CompetenciaAltaRequestDTO.java
 * - FactorAltaResponseDTO.java
 * - CompetenciaAltaResponseDTO.java
 */

export interface FactorAltaRequestDTO {
  nombre: string;
  descripcion: string;
}

export interface CompetenciaAltaRequestDTO {
  nombre: string;
  descripcion: string;
  factores: FactorAltaRequestDTO[];
}

export interface FactorAltaResponseDTO {
  id: number;
  nombre: string;
  descripcion: string;
  nroOrden: number;
}

export interface CompetenciaAltaResponseDTO {
  id: number;
  nombre: string;
  descripcion: string;
  factores: FactorAltaResponseDTO[];
}
