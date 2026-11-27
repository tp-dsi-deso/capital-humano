package com.sorbeterebanado.capital_humano.exception;

/** El cuestionario no existe. */
public class CuestionarioNoEncontradoException extends RuntimeException {
    public CuestionarioNoEncontradoException(Long id) {
        super("No existe el cuestionario " + id);
    }
}
