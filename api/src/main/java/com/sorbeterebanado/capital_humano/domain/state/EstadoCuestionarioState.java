package com.sorbeterebanado.capital_humano.domain.state;

import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.exception.EstadoCuestionarioInvalidoException;

import java.time.LocalDateTime;

/**
 * Patrón State del ciclo de vida del cuestionario (en el UML: {@code EstadoCuestionario} abstracta;
 * se renombra para no chocar con el enum JPA). Los estados no tienen atributos, por lo que se hicieron
 * singletons; el estado persistido sigue siendo el enum y se resuelve con {@link #de}.
 * Cada operación no soportada por el estado lanza {@link EstadoCuestionarioInvalidoException}.
 */
public abstract class EstadoCuestionarioState {

    /** Resuelve el comportamiento a partir del enum persistido. */
    public static EstadoCuestionarioState de(EstadoCuestionario estado) {
        return switch (estado) {
            case ACTIVO -> EstadoActivo.INSTANCIA;
            case EN_PROCESO -> EstadoEnProceso.INSTANCIA;
            case COMPLETO -> EstadoCompleto.INSTANCIA;
            case INCOMPLETO -> EstadoIncompleto.INSTANCIA;
            case SIN_CONTESTAR -> EstadoSinContestar.INSTANCIA;
        };
    }

    /** Valor del enum que este estado representa. */
    public abstract EstadoCuestionario valor();

    /** {@code true} si el cuestionario ya no admite operaciones del candidato. */
    public boolean esCerrado() {
        return false;
    }

    /** ACTIVO -> EN_PROCESO: activa cronómetro y contabiliza el primer acceso. */
    public void iniciar(Cuestionario c, LocalDateTime ahora) {
        throw noPermitida("iniciar");
    }

    /** EN_PROCESO: contabiliza un nuevo ingreso. */
    public void reanudar(Cuestionario c, LocalDateTime ahora) {
        throw noPermitida("reanudar");
    }

    /** EN_PROCESO: valida que se pueda responder un bloque. */
    public void responder(Cuestionario c) {
        throw noPermitida("responder");
    }

    /** EN_PROCESO -> COMPLETO. */
    public void finalizar(Cuestionario c, LocalDateTime ahora) {
        throw noPermitida("finalizar");
    }

    /** ACTIVO -> SIN_CONTESTAR, EN_PROCESO -> INCOMPLETO. */
    public void caducar(Cuestionario c, LocalDateTime ahora) {
        throw noPermitida("caducar");
    }

    private EstadoCuestionarioInvalidoException noPermitida(String operacion) {
        return new EstadoCuestionarioInvalidoException(
                "No se puede " + operacion + " un cuestionario en estado " + valor());
    }
}
