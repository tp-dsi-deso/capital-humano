
package com.sorbeterebanado.capital_humano.dto;

import java.util.List;

/**
 * Datos de una competencia registrada exitosamente
 * junto con sus factores asociados.
 *
 * @param id identificador de la competencia registrada.
 * @param nombre nombre de la competencia.
 * @param descripcion descripción de la competencia.
 * @param factores factores registrados junto con la competencia.
 */
public record CompetenciaAltaResponseDTO(
        Long id,
        String nombre,
        String descripcion,
        List<FactorAltaResponseDTO> factores
) {
}
