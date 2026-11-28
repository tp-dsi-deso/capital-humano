package com.sorbeterebanado.capital_humano.dto;

/**
 * Resumen de un puesto para la grilla de búsqueda de orden de mérito.
 */
public record PuestoOrdenMeritoDTO(
        Long codigo,
        String nombre,
        String empresa,
        int cantidadCandidatos,
                int cantidadEvaluaciones,
        int cantidadEvaluacionesCompletas) {
}