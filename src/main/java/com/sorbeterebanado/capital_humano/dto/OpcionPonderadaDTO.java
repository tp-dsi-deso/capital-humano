package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Representa una opción de respuesta con su orden de visualización y
 * ponderación entera (0 a 10).
 */
public record OpcionPonderadaDTO(
                @NotNull(message = "El orden de cada opción es obligatorio.") @Min(value = 1, message = "El orden de las opciones debe ser mayor a cero.") Integer orden,

                @NotBlank(message = "Todas las opciones deben tener una descripción.") @Size(max = 300, message = "La descripción de cada opción no puede superar los 300 caracteres.") String descripcion,

                @NotNull(message = "Todas las opciones deben tener una ponderación.") @Min(value = 0, message = "Las ponderaciones deben estar entre 0 y 10.") @Max(value = 10, message = "Las ponderaciones deben estar entre 0 y 10.") Integer ponderacion) {
}