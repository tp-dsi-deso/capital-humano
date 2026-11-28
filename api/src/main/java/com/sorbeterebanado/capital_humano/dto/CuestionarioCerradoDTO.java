package com.sorbeterebanado.capital_humano.dto;

import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import java.time.LocalDateTime;

/**
 * Resumen de un cuestionario cerrado con su motivo, fecha de cierre, progreso
 * registrado y contexto del candidato y puesto.
 */
public record CuestionarioCerradoDTO(
        Long cuestionarioId,
        EstadoCuestionario estado,
        MotivoCierre motivo,
        String mensaje,
        LocalDateTime fechaHoraFinalizacion,
                String candidatoNombre,
        String puestoNombre,
                String empresaNombre,
                String tipoDocumento,
                String nroDocumento,
                int tiempoMaximoMinutos,
                int tiempoMaxActivoMinutos,
                int accesosUtilizados,
                int cantMaxAccesos,
                long tiempoOcupadoSegundos,
                int preguntasContestadas,
                int bloquesCompletados,
                int totalBloques) {
}