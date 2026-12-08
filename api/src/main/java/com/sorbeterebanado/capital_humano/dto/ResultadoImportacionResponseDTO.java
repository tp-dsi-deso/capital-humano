package com.sorbeterebanado.capital_humano.dto;

import java.util.List;

public record ResultadoImportacionResponseDTO(
        int creados,
        int actualizados,
        int eliminados,
        int sinCambios,
        List<CandidatoImportadoResponseDTO> candidatos) {
}
