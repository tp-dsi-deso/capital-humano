package com.sorbeterebanado.capital_humano.dto;

/** Datos de la pantalla "Reanudar cuestionario" (estando EN_PROCESO vigente con ingresos disponibles). */
public record ResumenReanudacionDTO(
        Long cuestionarioId,
        String candidatoNombre,
        String puestoNombre,
        String empresaNombre,
        String tipoDocumento,
        String nroDocumento,
        long tiempoRestanteSegundos,
        int accesosUtilizados,
        int cantMaxAccesos,
        int bloquesCompletados,
        int totalBloques,
        int numeroBloqueARetomar,
        String instrucciones) {
}
