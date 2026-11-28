package com.sorbeterebanado.capital_humano.dto;

/**
 * Datos de un candidato mostrados en la búsqueda de evaluación,
 * indicando si está disponible o bloqueado por un cuestionario en curso.
 */
public record CandidatoBusquedaDTO(
        Long id,
        String nombre,
        String apellido,
        String tipoDocumento,
        String nroDocumento,
        boolean evaluable) {
}