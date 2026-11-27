package com.sorbeterebanado.capital_humano.dto;

/**
 * Resumen de un puesto y su empresa para el selector de evaluación.
 */
public record PuestoBusquedaDTO(
        Long id,
        String nombre,
        EmpresaDTO empresa) {
}