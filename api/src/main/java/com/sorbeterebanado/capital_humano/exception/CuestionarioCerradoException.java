package com.sorbeterebanado.capital_humano.exception;

import com.sorbeterebanado.capital_humano.dto.CuestionarioCerradoDTO;

/**
 * El cuestionario está cerrado (o se acaba de cerrar por vencimiento). Transporta el DTO para el
 * cuerpo de la respuesta.
 */
public class CuestionarioCerradoException extends RuntimeException {
    private final transient CuestionarioCerradoDTO cierre;

    public CuestionarioCerradoException(CuestionarioCerradoDTO cierre) {
        super(cierre.mensaje());
        this.cierre = cierre;
    }

    public CuestionarioCerradoDTO getCierre() {
        return cierre;
    }
}
