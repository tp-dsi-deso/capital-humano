package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 * Datos necesarios para asociar una competencia a un nuevo puesto.
 *
 * @param competenciaId identificador de la competencia seleccionada.
 * @param puntajeMinimo puntaje mínimo requerido para la competencia.
 */
public record PuestoCompetenciaAltaRequestDTO(

        @NotNull(message = "Debe seleccionar una competencia.")
        @Positive(message = "El identificador de la competencia debe ser positivo.")
        Long competenciaId,

        @NotNull(message = "Debe ingresar el puntaje mínimo.")
        @Min(value = 0, message = "El puntaje mínimo no puede ser menor a 0.")
        @Max(value = 10, message = "El puntaje mínimo no puede superar 10.")
        Integer puntajeMinimo

) {
}
