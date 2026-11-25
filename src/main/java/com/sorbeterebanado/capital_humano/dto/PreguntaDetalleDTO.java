package com.sorbeterebanado.capital_humano.dto;

import com.sorbeterebanado.capital_humano.domain.EstadoUsoPregunta;

import java.util.List;

/**
 * Detalle completo de una pregunta con sus opciones ponderadas y estado de
 * disponibilidad.
 */
public record PreguntaDetalleDTO(
        Long id,
        Long competenciaId,
        String nombreCompetencia,
        Long factorId,
        String nombreFactor,
        String nombrePregunta,
        String enunciado,
        String descripcion,
        EstadoUsoPregunta estadoUso,
        boolean editable,
        List<OpcionPonderadaDTO> opciones) {
}