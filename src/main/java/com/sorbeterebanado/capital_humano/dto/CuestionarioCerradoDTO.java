package com.sorbeterebanado.capital_humano.dto;

import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import java.time.LocalDateTime;

/** Pantalla "Cuestionario cerrado": motivo exacto y fecha de cierre. */
public record CuestionarioCerradoDTO(
        Long cuestionarioId,
        EstadoCuestionario estado,
        MotivoCierre motivo,
        String mensaje,
        LocalDateTime fechaHoraFinalizacion,
        String puestoNombre,
        String empresaNombre) {
}
