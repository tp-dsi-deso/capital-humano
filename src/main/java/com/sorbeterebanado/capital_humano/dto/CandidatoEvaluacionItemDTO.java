package com.sorbeterebanado.capital_humano.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

//estado del cuestionario del candidato 
public record CandidatoEvaluacionItemDTO(
        Long codigoEvaluacion,
        String nombreEvaluacion,
        BigDecimal puntajeObtenido,
        String estadoCuestionario,
        LocalDateTime fechaInicio,
        LocalDateTime fechaFin,
        LocalDateTime fechaUltimoAcceso,
        int cantidadAccesos) {
}
