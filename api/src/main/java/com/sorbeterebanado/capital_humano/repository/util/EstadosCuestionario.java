package com.sorbeterebanado.capital_humano.repository.util;

import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;

import java.util.Set;

/**
 * Agrupaciones de {@link EstadoCuestionario} usadas para calcular el estado de uso de una pregunta.
 */
public final class EstadosCuestionario {
    /** Cuestionarios cerrados: una pregunta usada en ellos queda BLOQUEADA. */
    public static final Set<EstadoCuestionario> CERRADOS = Set.of(
            EstadoCuestionario.COMPLETO,
            EstadoCuestionario.INCOMPLETO,
            EstadoCuestionario.SIN_CONTESTAR);

    /** Cuestionarios abiertos: una pregunta usada en ellos (y no bloqueada) está EN_CURSO. */
    public static final Set<EstadoCuestionario> ABIERTOS = Set.of(
            EstadoCuestionario.ACTIVO,
            EstadoCuestionario.EN_PROCESO);

    private EstadosCuestionario() {
    }
}
