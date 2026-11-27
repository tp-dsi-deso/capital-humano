package com.sorbeterebanado.capital_humano.dto;

import java.time.LocalDateTime;

/**
 * Confirmación de finalización exitosa para el candidato. Por confidencialidad
 * no expone ningún puntaje.
 */
public record CuestionarioFinalizadoDTO(
        Long cuestionarioId,
                String candidatoNombre,
        String puestoNombre,
        String empresaNombre,
                String tipoDocumento,
                String nroDocumento,
                LocalDateTime fechaHoraFinalizacion,
                int accesosUtilizados,
                int cantMaxAccesos,
                long tiempoOcupadoSegundos,
                int preguntasContestadas,
                int totalBloques) {
}