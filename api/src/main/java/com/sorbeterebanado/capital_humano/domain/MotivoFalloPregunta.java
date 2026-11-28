package com.sorbeterebanado.capital_humano.domain;

/**
 * Motivo específico de conflicto al intentar registrar o modificar una pregunta
 * duplicada dentro de un mismo factor.
 */
public enum MotivoFalloPregunta {
    NOMBRE_DUPLICADO,
    ENUNCIADO_DUPLICADO,
    NOMBRE_Y_ENUNCIADO_DUPLICADOS
}