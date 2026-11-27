package com.sorbeterebanado.capital_humano.dto;

/**
 * Datos mínimos de un factor activo asociado a una competencia para selectores del frontend.
 */
public record FactorCatalogoDTO(
        Long id,
        Long competenciaId,
        String nombre) {
}