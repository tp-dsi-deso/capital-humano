package com.sorbeterebanado.capital_humano.dto;

/**
 * Datos de una competencia asociada a un puesto registrado.
 *
 * @param competenciaId identificador de la competencia.
 * @param nombreCompetencia nombre de la competencia.
 * @param puntajeMinimo puntaje mínimo requerido.
 */
public record PuestoCompetenciaAltaResponseDTO(
        Long competenciaId,
        String nombreCompetencia,
        Integer puntajeMinimo
) {
}
