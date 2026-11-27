package com.sorbeterebanado.capital_humano.domain.state;

import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;

/** Estado terminal. Todos los bloques fueron respondidos y los puntajes calculados.*/
public final class EstadoCompleto extends EstadoCuestionarioState {
    static final EstadoCompleto INSTANCIA = new EstadoCompleto();

    private EstadoCompleto() {
    }

    @Override
    public EstadoCuestionario valor() {
        return EstadoCuestionario.COMPLETO;
    }

    @Override
    public boolean esCerrado() {
        return true;
    }
}
