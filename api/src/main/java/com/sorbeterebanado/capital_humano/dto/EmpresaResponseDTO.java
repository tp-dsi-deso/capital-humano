package com.sorbeterebanado.capital_humano.dto;

/**
 * Datos básicos de una empresa cliente.
 *
 * @param id identificador de la empresa.
 * @param nombre nombre de la empresa.
 */
public record EmpresaResponseDTO(
        Long id,
        String nombre
) {
}