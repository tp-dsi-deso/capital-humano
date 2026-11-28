package com.sorbeterebanado.capital_humano.exception;

/**
 * Excepción lanzada cuando una entidad solicitada por identificador no existe
 * en la base de datos o se encuentra dada de baja lógicamente.
 * El manejador global la traduce a una respuesta HTTP 404 (Not Found).
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}