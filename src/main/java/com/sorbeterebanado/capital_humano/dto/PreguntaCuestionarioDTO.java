package com.sorbeterebanado.capital_humano.dto;

import java.util.List;

/** Pregunta visible al candidato (sin competencia ni factor). Opciones ordenadas por {@code orden}.*/
public record PreguntaCuestionarioDTO(Long idPregunta, int numeroCorrelativo, String enunciado,
        List<OpcionCuestionarioDTO> opciones) {
}
