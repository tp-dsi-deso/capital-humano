package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Datos requeridos para dar de alta una pregunta con sus opciones ponderadas.
 */
public record PreguntaAltaDTO(
        @NotNull(message = "Debe seleccionar un factor válido.") @Positive(message = "Debe seleccionar un factor válido.") Long factorId,

        @NotBlank(message = "El nombre de la pregunta es obligatorio.") @Size(max = 150, message = "El nombre de la pregunta no puede superar los 150 caracteres.") String nombre,

        @NotBlank(message = "El enunciado de la pregunta es obligatorio.") @Size(max = 1000, message = "El enunciado de la pregunta no puede superar los 1000 caracteres.") String enunciado,

        @Size(max = 1000, message = "La descripción de la pregunta no puede superar los 1000 caracteres.") String descripcion,

        @NotNull(message = "La pregunta debe tener al menos dos opciones.") @Size(min = 2, message = "La pregunta debe tener al menos dos opciones.") List<@NotNull(message = "Existe una opción sin datos.") @Valid OpcionPonderadaDTO> opciones) {
}