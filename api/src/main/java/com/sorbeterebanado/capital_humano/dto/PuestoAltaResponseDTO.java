
package com.sorbeterebanado.capital_humano.dto;

import java.util.List;

/**
 * Datos de un puesto registrado exitosamente junto con
 * su empresa y sus competencias requeridas.
 *
 * @param id identificador del puesto registrado.
 * @param nombre nombre del puesto.
 * @param descripcion descripción del puesto.
 * @param empresa datos de la empresa asociada.
 * @param competencias competencias asociadas al puesto.
 */
public record PuestoAltaResponseDTO(
        Long id,
        String nombre,
        String descripcion,
        EmpresaResponseDTO empresa,
        List<PuestoCompetenciaAltaResponseDTO> competencias
) {
}

