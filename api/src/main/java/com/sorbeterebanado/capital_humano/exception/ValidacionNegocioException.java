package com.sorbeterebanado.capital_humano.exception;

import lombok.Getter;

import java.util.List;

/**
 * Excepción lanzada cuando los datos de entrada incumplen validaciones de
 * negocio o consistencia de conjunto (por ejemplo, ponderaciones que no suman
 * 10 o cantidad insuficiente de opciones).
 * Permite adjuntar múltiples mensajes de error simultáneos. El manejador global
 * la traduce a HTTP 400 (Bad Request).
 */
@Getter
public class ValidacionNegocioException extends RuntimeException {

    private final List<String> errores;

    public ValidacionNegocioException(String mensaje) {
        this(mensaje, List.of());
    }

    public ValidacionNegocioException(String mensaje, List<String> errores) {
        super(mensaje);
        this.errores = errores != null ? List.copyOf(errores) : List.of();
    }
}