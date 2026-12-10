package com.sorbeterebanado.capital_humano.dto;

import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;

/**
 * DTO de salida que expone los datos básicos de un candidato y el estado
 * efectivo de su cuestionario dentro de la última evaluación del consultor.
 */
public record CandidatoEstadoEvaluacionResponseDTO(
        Long nroCandidato,
        String nombre,
        String apellido,
        EstadoCuestionario estado) {
}
