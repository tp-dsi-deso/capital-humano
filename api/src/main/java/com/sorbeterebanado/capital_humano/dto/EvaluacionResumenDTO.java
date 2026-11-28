package com.sorbeterebanado.capital_humano.dto;

import java.time.LocalDateTime;

/**
 * Resumen de una evaluación asociada a un puesto para su selección en el orden
 * de mérito.
 */
public record EvaluacionResumenDTO(
        Long codigo,
        String descripcion,
                LocalDateTime fechaCreacion,
                int cantidadCandidatos,
                int cantidadCompletos) {
}