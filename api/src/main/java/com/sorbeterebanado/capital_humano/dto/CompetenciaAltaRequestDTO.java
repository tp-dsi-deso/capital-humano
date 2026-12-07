
package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Datos necesarios para dar de alta una nueva competencia
 * junto con sus factores asociados.
 *
 * @param nombre nombre de la competencia.
 * @param descripcion descripción de la competencia.
 * @param factores factores asociados a la competencia.
 */
public record CompetenciaAltaRequestDTO(

        @NotBlank(message = "Debe ingresar el nombre de la competencia.")
        @Size(max = 150, message = "El nombre de la competencia no puede superar los 150 caracteres.")
        String nombre,

        @NotBlank(message = "Debe ingresar la descripción de la competencia.")
        @Size(max = 1000, message = "La descripción de la competencia no puede superar los 1000 caracteres.")
        String descripcion,

        @NotNull(message = "Debe proporcionar la lista de factores.")
        List<@NotNull(message = "La lista no puede contener factores nulos.")
                @Valid FactorAltaRequestDTO> factores

) {
}
