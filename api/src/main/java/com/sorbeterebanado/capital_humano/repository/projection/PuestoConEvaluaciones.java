package com.sorbeterebanado.capital_humano.repository.projection;

/**
 * Resumen de un puesto con al menos una evaluación.
 *
 * @param puestoId                  id del puesto.
 * @param puestoNombre              nombre del puesto.
 * @param empresaId                 id de la empresa del puesto.
 * @param empresaNombre             nombre de la empresa.
 * @param cantEvaluaciones          cantidad de evaluaciones del puesto.
 * @param cantCandidatos            cantidad de candidatos distintos evaluados.
 * @param cantCuestionarios         cantidad total de cuestionarios generados.
 * @param cantCuestionariosCompletos cantidad de cuestionarios en estado COMPLETO.
 */
public record PuestoConEvaluaciones(
        Long puestoId,
        String puestoNombre,
        Long empresaId,
        String empresaNombre,
        Long cantEvaluaciones,
        Long cantCandidatos,
        Long cantCuestionarios,
        Long cantCuestionariosCompletos) {
}
