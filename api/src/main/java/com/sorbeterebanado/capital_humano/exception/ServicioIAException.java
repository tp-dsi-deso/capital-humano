package com.sorbeterebanado.capital_humano.exception;

/**
 * Representa un fallo durante la generación de una pregunta
 * mediante un servicio externo de inteligencia artificial.
 */
public class ServicioIAException extends RuntimeException {

    /**
     * Crea la excepción con el mensaje correspondiente.
     *
     * @param mensaje descripción del error.
     */
    public ServicioIAException(String mensaje) {
        super(mensaje);
    }
}