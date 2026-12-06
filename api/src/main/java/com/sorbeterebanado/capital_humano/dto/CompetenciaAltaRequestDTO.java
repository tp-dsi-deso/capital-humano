package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Datos necesarios para dar de alta una nueva competencia.
 *
 * @param nombre nombre de la competencia.
 * @param descripcion descripción de la competencia.
 */
public record CompetenciaAltaRequestDTO(

        @NotBlank(message = "Debe ingresar el nombre de la competencia.")
        @Size(max = 150, message = "El nombre de la competencia no puede superar los 150 caracteres.")
        String nombre,

        @NotBlank(message = "Debe ingresar la descripción de la competencia.")
        @Size(max = 1000, message = "La descripción de la competencia no puede superar los 1000 caracteres.")
        String descripcion

) {
}