package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos necesarios para dar de alta un factor asociado a una competencia.
 *
 * @param nombre nombre del factor.
 * @param descripcion descripción del factor.
 */
public record FactorAltaRequestDTO(

        @NotBlank(message = "Debe ingresar el nombre del factor.")
        @Size(max = 150, message = "El nombre del factor no puede superar los 150 caracteres.")
        String nombre,

        @NotBlank(message = "Debe ingresar la descripción del factor.")
        @Size(max = 1000, message = "La descripción del factor no puede superar los 1000 caracteres.")
        String descripcion

) {
}