package com.sorbeterebanado.capital_humano.dto;

import java.time.LocalDateTime;
import java.util.List;

//orden de merito para un puesto, primero aptos por puntaje y despues no aptos
public record OrdenMeritoDTO(
        String puestoNombre,
        String empresaNombre,
        String evaluacionesConsideradas,
        LocalDateTime fechaEmision,
        String consultorEmisor,
        int totalAptos,
        int totalNoAptos,
        List<CandidatoAptoDTO> candidatosAptos,
        List<CandidatoNoAptoDTO> candidatosNoAptos) {
}
