package com.sorbeterebanado.capital_humano.dto;

/**
 * Cuestionario creado para un candidato dentro de una evaluación,
 * incluyendo la clave aleatoria de ingreso asignada.
 */
public record CuestionarioGeneradoDTO(
        Long id,
        String claveIngreso,
        CandidatoBusquedaDTO candidato) {
}