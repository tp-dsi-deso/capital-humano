package com.sorbeterebanado.capital_humano.dto;

/**
 * Estado de un factor dentro del detalle de una competencia de un puesto a
 * evaluar,
 * con la cantidad de preguntas activas y si cumple el mínimo requerido.
 */
public record FactorEvaluacionDTO(
        Long id,
        String nombre,
        int cantidadPreguntasDisponibles,
        boolean evaluable) {
}