package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Datos de entrada para generar una evaluación y los cuestionarios
 * de los candidatos seleccionados.
 */
public record EvaluacionAltaDTO(
        @NotNull Long puestoId,
        @NotEmpty List<@NotNull Long> candidatosIds) {
}