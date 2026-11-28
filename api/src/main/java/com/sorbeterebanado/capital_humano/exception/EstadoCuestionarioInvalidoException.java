package com.sorbeterebanado.capital_humano.exception;

/** Operación no permitida en el estado actual del cuestionario. */
public class EstadoCuestionarioInvalidoException extends RuntimeException {
    public EstadoCuestionarioInvalidoException(String mensaje) {
        super(mensaje);
    }
}
