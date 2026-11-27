package com.sorbeterebanado.capital_humano.exception;

/** Bloque fuera de secuencia o respuestas incompletas/inválidas.*/
public class BloqueInvalidoException extends RuntimeException {
    public BloqueInvalidoException(String mensaje) {
        super(mensaje);
    }
}
