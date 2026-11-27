package com.sorbeterebanado.capital_humano.domain.state;

import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;

import java.time.LocalDateTime;

/** Cuestionario iniciado y vigente: el cronómetro corre desde {@code fechaPrimerIngreso}. */
public final class EstadoEnProceso extends EstadoCuestionarioState {
    static final EstadoEnProceso INSTANCIA = new EstadoEnProceso();

    private EstadoEnProceso() {
    }

    @Override
    public EstadoCuestionario valor() {
        return EstadoCuestionario.EN_PROCESO;
    }

    @Override
    public void reanudar(Cuestionario c, LocalDateTime ahora) {
        c.incrementarAccesos();
        c.setFechaUltimoIngreso(ahora);
    }

    @Override
    public void responder(Cuestionario c) {
        // Permitido: la transición ocurre recién en finalizar().
    }

    @Override
    public void finalizar(Cuestionario c, LocalDateTime ahora) {
        c.setEstado(EstadoCuestionario.COMPLETO);
        c.setFechaHoraFinalizacion(ahora);
    }

    @Override
    public void caducar(Cuestionario c, LocalDateTime ahora) {
        c.setEstado(EstadoCuestionario.INCOMPLETO);
        c.setFechaHoraFinalizacion(ahora);
    }
}
