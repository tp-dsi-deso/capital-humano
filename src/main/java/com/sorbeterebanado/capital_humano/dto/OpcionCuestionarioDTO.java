package com.sorbeterebanado.capital_humano.dto;

/** Opción visible al candidato. No expone la ponderación. */
public record OpcionCuestionarioDTO(Long idOpcion, int orden, String descripcion) {
}
