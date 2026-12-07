package com.sorbeterebanado.capital_humano.dto;

/**
 * Datos de un factor registrado exitosamente.
 *
 * @param id identificador del factor registrado.
 * @param nombre nombre del factor.
 * @param descripcion descripción del factor.
 * @param nroOrden número de orden del factor dentro de la competencia.
 */
public record FactorAltaResponseDTO(
        Long id,
        String nombre,
        String descripcion,
        Integer nroOrden
) {
}