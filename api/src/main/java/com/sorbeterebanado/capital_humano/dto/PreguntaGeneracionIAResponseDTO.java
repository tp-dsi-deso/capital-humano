package com.sorbeterebanado.capital_humano.dto;

import java.util.List;

/**
 * Datos de una propuesta de pregunta generada mediante
 * inteligencia artificial, sin persistir en la base de datos.
 *
 * @param competenciaId identificador de la competencia seleccionada.
 * @param factorId identificador del factor seleccionado.
 * @param nombre nombre de la pregunta generada.
 * @param enunciado enunciado de la pregunta generada.
 * @param descripcion descripción opcional de la pregunta.
 * @param opciones opciones de respuesta generadas.
 */
public record PreguntaGeneracionIAResponseDTO(
        Long competenciaId,
        Long factorId,
        String nombre,
        String enunciado,
        String descripcion,
        List<OpcionPonderadaGeneracionIAResponseDTO> opciones
) {
}