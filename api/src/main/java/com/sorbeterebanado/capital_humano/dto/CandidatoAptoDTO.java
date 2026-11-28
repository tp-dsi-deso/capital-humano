package com.sorbeterebanado.capital_humano.dto;

import java.math.BigDecimal;

//Candidato que completo todas las evaluaciones con el puntaje minimo
public record CandidatoAptoDTO(
        Long nroCandidato,
        String tipoDocumento,
        String nroDocumento,
        String apellido,
        String nombre,
        BigDecimal puntajeTotal) {
}
