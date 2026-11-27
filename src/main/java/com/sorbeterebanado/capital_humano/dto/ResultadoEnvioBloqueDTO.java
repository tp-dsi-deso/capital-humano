package com.sorbeterebanado.capital_humano.dto;

/**
 * Resultado de enviar:
 *      o bien el siguiente bloque ({@code finalizado=false})
 *      o bien el resumen de finalización ({@code finalizado=true}).
 */
public record ResultadoEnvioBloqueDTO(
        boolean finalizado,
        BloquePreguntasDTO siguienteBloque,
        CuestionarioFinalizadoDTO resumenFinalizacion) {

    public static ResultadoEnvioBloqueDTO continuar(BloquePreguntasDTO siguiente) {
        return new ResultadoEnvioBloqueDTO(false, siguiente, null);
    }

    public static ResultadoEnvioBloqueDTO finalizado(CuestionarioFinalizadoDTO resumen) {
        return new ResultadoEnvioBloqueDTO(true, null, resumen);
    }
}
