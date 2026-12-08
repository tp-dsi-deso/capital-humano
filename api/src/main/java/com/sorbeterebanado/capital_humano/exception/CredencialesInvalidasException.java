package com.sorbeterebanado.capital_humano.exception;

/**
 * Las credenciales recibidas no corresponden a ningún usuario habilitado.
 * Se traduce a HTTP 401. El mensaje es deliberadamente genérico para no revelar
 * si falló el usuario, el documento o la clave.
 */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
