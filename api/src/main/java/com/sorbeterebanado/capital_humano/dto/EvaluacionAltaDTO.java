package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.List;

/**
 * Datos de entrada para generar una evaluación y los cuestionarios
 * de los candidatos seleccionados.
 */
public record EvaluacionAltaDTO(
                @NotNull(message = "Debe seleccionar un puesto válido.") @Positive(message = "Debe seleccionar un puesto válido.") Long puestoId,
                @NotEmpty(message = "Debe seleccionar al menos un candidato para evaluar.") List<@NotNull(message = "Todos los códigos de candidato deben ser mayores a cero.") @Positive(message = "Todos los códigos de candidato deben ser mayores a cero.") Long> candidatosNros) {
}