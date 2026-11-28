package com.sorbeterebanado.capital_humano.exception;

import lombok.Getter;

import java.util.List;

/**
 * Excepción lanzada cuando una operación con datos bien formados viola una
 * regla de negocio o entra en conflicto con el estado actual del sistema
 * (por ejemplo, registros duplicados, preguntas bloqueadas o candidatos con
 * cuestionarios activos).
 * Incluye un código identificador de la regla violada y una lista opcional de
 * detalles afectados. El manejador global la traduce a HTTP 409 (Conflict).
 */
@Getter
public class ReglaNegocioException extends RuntimeException {

    private final String codigo;
    private final List<String> detalles;

    public ReglaNegocioException(String codigo, String mensaje) {
        this(codigo, mensaje, List.of());
    }

    public ReglaNegocioException(String codigo, String mensaje, List<String> detalles) {
        super(mensaje);
        this.codigo = codigo;
        this.detalles = detalles != null ? List.copyOf(detalles) : List.of();
    }
}