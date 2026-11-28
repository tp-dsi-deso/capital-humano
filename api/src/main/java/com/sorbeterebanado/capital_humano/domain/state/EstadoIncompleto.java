package com.sorbeterebanado.capital_humano.domain.state;

import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;

/** Estado terminal. Cerrado por vencimiento del tiempo de resolución o por agotar los ingresos. */
public final class EstadoIncompleto extends EstadoCuestionarioState {
    static final EstadoIncompleto INSTANCIA = new EstadoIncompleto();

    private EstadoIncompleto() {
    }

    @Override
    public EstadoCuestionario valor() {
        return EstadoCuestionario.INCOMPLETO;
    }

    @Override
    public boolean esCerrado() {
        return true;
    }
}
