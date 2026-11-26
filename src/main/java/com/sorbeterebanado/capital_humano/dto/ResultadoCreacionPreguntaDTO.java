
package com.sorbeterebanado.capital_humano.dto;

import com.sorbeterebanado.capital_humano.domain.MotivoFalloPregunta;

/**
 * Representa el resultado del alta de una pregunta.
 */
public record ResultadoCreacionPreguntaDTO(
        boolean exitoso,
        int codigoGenerado,
        MotivoFalloPregunta motivoFallo) {
}
