package com.sorbeterebanado.capital_humano.dto;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Resumen devuelto tras generar una evaluación, con el puesto evaluado
 * y el listado de cuestionarios y claves generadas.
 */
public record EvaluacionGeneradaDTO(
                Long id,
                LocalDateTime fechaCreacion,
                PuestoBusquedaDTO puesto,
                int cantidadCandidatos,
                List<CuestionarioGeneradoDTO> cuestionarios) {
}