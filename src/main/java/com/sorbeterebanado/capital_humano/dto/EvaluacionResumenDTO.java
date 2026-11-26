package com.sorbeterebanado.capital_humano.dto;

import java.time.LocalDateTime;

//evaluacion del puesto
public record EvaluacionResumenDTO(
        Long codigo,
        String descripcion,
        LocalDateTime fechaCreacion) {
}
