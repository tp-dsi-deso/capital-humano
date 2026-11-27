package com.sorbeterebanado.capital_humano.domain.state;

import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;

import java.time.LocalDateTime;

/** Cuestionario creado que el candidato todavía no inició. */
public final class EstadoActivo extends EstadoCuestionarioState {
    static final EstadoActivo INSTANCIA = new EstadoActivo();

    private EstadoActivo() {
    }

    @Override
    public EstadoCuestionario valor() {
        return EstadoCuestionario.ACTIVO;
    }

    @Override
    public void iniciar(Cuestionario c, LocalDateTime ahora) {
        c.setEstado(EstadoCuestionario.EN_PROCESO);
        c.setFechaPrimerIngreso(ahora);
        c.setFechaUltimoIngreso(ahora);
        c.incrementarAccesos();
    }

    @Override
    public void caducar(Cuestionario c, LocalDateTime ahora) {
        c.setEstado(EstadoCuestionario.SIN_CONTESTAR);
        c.setFechaHoraFinalizacion(ahora);
    }
}
