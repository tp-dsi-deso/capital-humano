package com.sorbeterebanado.capital_humano.domain.state;

import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;

/** Estado terminal. Cerrado porque el candidato nunca lo inició dentro del plazo de activación. */
public final class EstadoSinContestar extends EstadoCuestionarioState {
    static final EstadoSinContestar INSTANCIA = new EstadoSinContestar();

    private EstadoSinContestar() {
    }

    @Override
    public EstadoCuestionario valor() {
        return EstadoCuestionario.SIN_CONTESTAR;
    }

    @Override
    public boolean esCerrado() {
        return true;
    }
}
