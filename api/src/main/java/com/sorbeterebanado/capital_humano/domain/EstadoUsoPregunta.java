package com.sorbeterebanado.capital_humano.domain;

/**
 * Estado de una pregunta según su participación en cuestionarios,
 * que determina si puede ser modificada o eliminada.
 */
public enum EstadoUsoPregunta {
    LIBRE,
    EN_CURSO,
    BLOQUEADA
}
