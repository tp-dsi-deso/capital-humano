package com.sorbeterebanado.capital_humano.dto;

import java.util.List;

/**
 * Detalle completo de un puesto para evaluar un candidato en un puesto,
 * incluyendo sus competencias, factores disponibles y si el puesto entero puede
 * ser evaluado.
 */
public record PuestoDetalleDTO(
        Long id,
        String nombre,
        String descripcion,
        EmpresaDTO empresa,
        List<CompetenciaEvaluacionDTO> competencias,
        boolean evaluable) {
}