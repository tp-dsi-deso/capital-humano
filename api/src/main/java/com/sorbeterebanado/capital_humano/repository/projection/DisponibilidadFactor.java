package com.sorbeterebanado.capital_humano.repository.projection;

/**
 * Fila de detalle de un puesto: una competencia requerida, uno de sus factores
 * activos y cuántas preguntas activas tiene ese factor.
 * <p>
 * Si la competencia no tiene factores activos aparece una sola fila con los datos
 * del factor en {@code null} y {@code preguntasActivas = 0}.
 *
 * @param competenciaId     id de la competencia.
 * @param competenciaNombre nombre de la competencia.
 * @param factorId          id del factor activo, o {@code null} si no tiene.
 * @param factorNombre      nombre del factor, o {@code null}.
 * @param factorNroOrden    número de orden del factor, o {@code null}.
 * @param puntajeMinimo     puntaje mínimo exigido por el puesto en esa competencia.
 * @param preguntasActivas  cantidad de preguntas no eliminadas del factor (0 si no hay).
 */
public record DisponibilidadFactor(
        Long competenciaId,
        String competenciaNombre,
        Long factorId,
        String factorNombre,
        Integer factorNroOrden,
        Integer puntajeMinimo,
        Long preguntasActivas) {
}
