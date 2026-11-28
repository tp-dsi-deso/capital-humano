package com.sorbeterebanado.capital_humano.dto;

import java.util.List;

/**
 * Datos de un bloque activo del cuestionario, incluyendo el contexto visible en
 * la cabecera y el estado de tiempo e ingresos.
 */
public record BloquePreguntasDTO(
        Long cuestionarioId,
                String candidatoNombre,
                String puestoNombre,
                String empresaNombre,
                String tipoDocumento,
                String nroDocumento,
        int numeroBloque,
        int totalBloques,
        int numeroPreguntaInicial,
        int totalPreguntas,
        long tiempoRestanteSegundos,
        int accesoActual,
        int cantMaxAccesos,
        List<PreguntaCuestionarioDTO> preguntas) {
}