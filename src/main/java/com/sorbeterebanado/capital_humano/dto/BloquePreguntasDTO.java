package com.sorbeterebanado.capital_humano.dto;

import java.util.List;

/**
 * Bloque del wizard.
 * {@code numeroPreguntaInicial} permite la numeración global (por ejemplo "Pregunta 6 de 20").
 */
public record BloquePreguntasDTO(
        Long cuestionarioId,
        int numeroBloque,
        int totalBloques,
        int numeroPreguntaInicial,
        int totalPreguntas,
        long tiempoRestanteSegundos,
        int accesoActual,
        int cantMaxAccesos,
        List<PreguntaCuestionarioDTO> preguntas) {
}
