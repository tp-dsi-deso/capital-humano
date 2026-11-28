package com.sorbeterebanado.capital_humano.dto;

import java.util.List;

/**
 * Competencia requerida por un puesto con su puntaje mínimo exigido,
 * indicador de evaluabilidad y sus factores activos.
 */
public record CompetenciaEvaluacionDTO(
        Long id,
        String nombre,
        Integer puntajeMinimo,
        boolean evaluable,
        List<FactorEvaluacionDTO> factores) {
}