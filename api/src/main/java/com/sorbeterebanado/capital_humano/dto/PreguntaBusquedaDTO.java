package com.sorbeterebanado.capital_humano.dto;

import com.sorbeterebanado.capital_humano.domain.EstadoUsoPregunta;

/**
 * Resumen de una pregunta mostrado en la grilla de gestión.
 */
public record PreguntaBusquedaDTO(
        Long id,
        String nombreCompetencia,
        String nombreFactor,
        String nombrePregunta,
        String enunciado,
        EstadoUsoPregunta estadoUso,
        boolean editable) {
}