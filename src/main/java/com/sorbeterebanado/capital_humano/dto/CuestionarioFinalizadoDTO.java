package com.sorbeterebanado.capital_humano.dto;

import java.time.LocalDateTime;

/** Confirmación al candidato. Por confidencialidad NO incluye ningún puntaje.*/
public record CuestionarioFinalizadoDTO(
        Long cuestionarioId,
        String puestoNombre,
        String empresaNombre,
        LocalDateTime fechaHoraFinalizacion) {
}
