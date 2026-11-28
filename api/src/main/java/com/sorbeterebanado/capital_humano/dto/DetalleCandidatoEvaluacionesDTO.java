package com.sorbeterebanado.capital_humano.dto;

import java.math.BigDecimal;
import java.util.List;

//informacion del candidato por evaluacion, separada para mostrar si necesario
public record DetalleCandidatoEvaluacionesDTO(
        Long nroCandidato,
        String nombreCompleto,
        String tipoDocumento,
        String nroDocumento,
        BigDecimal puntajeTotal,
        List<CandidatoEvaluacionItemDTO> evaluaciones) {
}
