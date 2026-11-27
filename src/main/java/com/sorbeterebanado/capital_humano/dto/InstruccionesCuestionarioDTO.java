package com.sorbeterebanado.capital_humano.dto;

/** Datos de la pantalla "Instrucciones para cuestionario".*/
public record InstruccionesCuestionarioDTO(
        Long cuestionarioId,
        String candidatoNombre,
        String puestoNombre,
        String empresaNombre,
        String tipoDocumento,
        String nroDocumento,
        int tiempoMaximoMinutos,
        int cantMaxAccesos,
        int totalBloques,
        int preguntasPorBloque,
        int totalPreguntas,
        String instrucciones) {
}
