package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/**
 * Datos editables para modificar una pregunta existente en estado libre.
 */
public record PreguntaModificacionDTO(
                @NotBlank @Size(max = 150) String nombre,
                @NotBlank @Size(max = 1000) String enunciado,
                @Size(max = 1000) String descripcion,
                @NotEmpty @Size(min = 2) List<@Valid OpcionPonderadaDTO> opciones) {
}