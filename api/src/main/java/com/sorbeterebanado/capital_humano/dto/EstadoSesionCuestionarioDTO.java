package com.sorbeterebanado.capital_humano.dto;

/**
 * Respuesta de la evaluación inicial de sesión.
 */
public record EstadoSesionCuestionarioDTO(
        TipoEstadoSesion tipo,
        CuestionarioCerradoDTO cierre,
        InstruccionesCuestionarioDTO instrucciones,
        ResumenReanudacionDTO resumenReanudacion) {

    public enum TipoEstadoSesion { CERRADO, INSTRUCCIONES, REANUDACION }

    public static EstadoSesionCuestionarioDTO cerrado(CuestionarioCerradoDTO cierre) {
        return new EstadoSesionCuestionarioDTO(TipoEstadoSesion.CERRADO, cierre, null, null);
    }

    public static EstadoSesionCuestionarioDTO instrucciones(InstruccionesCuestionarioDTO dto) {
        return new EstadoSesionCuestionarioDTO(TipoEstadoSesion.INSTRUCCIONES, null, dto, null);
    }

    public static EstadoSesionCuestionarioDTO reanudacion(ResumenReanudacionDTO dto) {
        return new EstadoSesionCuestionarioDTO(TipoEstadoSesion.REANUDACION, null, null, dto);
    }
}
