package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.*;

/**
 * Representa una opción de respuesta con su orden de visualización y
 * ponderación entera (0 a 10).
 */
public record OpcionPonderadaDTO(
        @NotNull @Min(1) Integer orden,
        @NotBlank @Size(max = 300) String descripcion,
        @NotNull @Min(0) @Max(10) Integer ponderacion) {
}