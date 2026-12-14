package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Respuesta enviada por el candidato (opción elegida para una pregunta). */
public record RespuestaDTO(
        @NotNull(message = "Cada respuesta debe indicar la pregunta.") @Positive(message = "El código de la pregunta debe ser mayor a cero.") Long idPregunta,

        @NotNull(message = "Cada respuesta debe indicar la opción elegida.") @Positive(message = "El código de la opción debe ser mayor a cero.") Long idOpcion) {
}
