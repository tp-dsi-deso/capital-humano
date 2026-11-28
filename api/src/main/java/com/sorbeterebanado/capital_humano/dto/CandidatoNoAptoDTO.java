package com.sorbeterebanado.capital_humano.dto;

import java.math.BigDecimal;

//candidato que no completo todas las evaluaciones requeridas o no llega a puntaje mínimo
public record CandidatoNoAptoDTO(
        Long nroCandidato,
        String tipoDocumento,
        String nroDocumento,
        String apellido,
        String nombre,
        String motivo,
        BigDecimal puntajeTotal,
        boolean tieneCuestionariosCompletos) {
}
