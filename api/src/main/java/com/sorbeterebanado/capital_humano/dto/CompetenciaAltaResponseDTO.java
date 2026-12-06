package com.sorbeterebanado.capital_humano.dto;

/**
 * Datos de una competencia registrada exitosamente.
 *
 * @param id identificador de la competencia registrada.
 * @param nombre nombre de la competencia.
 * @param descripcion descripción de la competencia.
 */
public record CompetenciaAltaResponseDTO(
        Long id,
        String nombre,
        String descripcion
) {
}