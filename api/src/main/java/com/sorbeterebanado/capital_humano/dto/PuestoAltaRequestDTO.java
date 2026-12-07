
package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Datos necesarios para dar de alta un nuevo puesto
 * junto con sus competencias requeridas.
 *
 * @param nombre nombre del puesto.
 * @param descripcion descripción del puesto.
 * @param empresaId identificador de la empresa asociada.
 * @param competencias competencias requeridas por el puesto.
 */
public record PuestoAltaRequestDTO(

        @NotBlank(message = "Debe ingresar el nombre del puesto.")
        @Size(max = 150, message = "El nombre del puesto no puede superar los 150 caracteres.")
        String nombre,

        @NotBlank(message = "Debe ingresar la descripción del puesto.")
        @Size(max = 1000, message = "La descripción del puesto no puede superar los 1000 caracteres.")
        String descripcion,

        @NotNull(message = "Debe seleccionar una empresa.")
        @Positive(message = "El identificador de la empresa debe ser positivo.")
        Long empresaId,

        @NotNull(message = "Debe proporcionar la lista de competencias.")
        List<@NotNull(message = "La lista no puede contener competencias nulas.")
                @Valid PuestoCompetenciaAltaRequestDTO> competencias

) {
}

