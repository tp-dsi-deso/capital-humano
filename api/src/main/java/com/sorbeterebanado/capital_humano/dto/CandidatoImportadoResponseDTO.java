package com.sorbeterebanado.capital_humano.dto;

import com.sorbeterebanado.capital_humano.domain.AccionImportacion;

public record CandidatoImportadoResponseDTO(
        Long id,
        String apellido,
        String nombre,
        String tipoDocumento,
        String nroDocumento,
        String email,
        AccionImportacion accion) {
}
