package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Datos necesarios para solicitar la generación de una pregunta
 * mediante inteligencia artificial.
 *
 * @param competenciaId identificador de la competencia seleccionada.
 * @param factorId identificador del factor seleccionado.
 */
public record PreguntaGeneracionIARequestDTO(

        @NotNull(message = "Debe seleccionar una competencia.")
        @Positive(message = "El identificador de la competencia debe ser positivo.")
        Long competenciaId,

        @NotNull(message = "Debe seleccionar un factor.")
        @Positive(message = "El identificador del factor debe ser positivo.")
        Long factorId

) {
}