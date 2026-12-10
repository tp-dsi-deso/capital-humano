package com.sorbeterebanado.capital_humano.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO de salida que resume la última evaluación creada por el consultor activo
 * para el menú principal, incluyendo puesto, empresa, conteos de avance y el
 * estado efectivo de cada candidato.
 */
public record UltimaEvaluacionConsultorResponseDTO(
        Long evaluacionId,
        Long puestoId,
        String puestoNombre,
        String empresaNombre,
        LocalDateTime fechaCreacion,
        int cantidadCompletos,
        int cantidadTotal,
        List<CandidatoEstadoEvaluacionResponseDTO> candidatos) {
}
