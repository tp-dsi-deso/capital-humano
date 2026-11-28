package com.sorbeterebanado.capital_humano.exportacion;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Detalle individual de un candidato dentro de un reporte de orden de mérito.
 *
 * @param posicion          posición en el ranking (puede ser nula para candidatos
 *                          no aptos).
 * @param nroCandidato      identificador del candidato.
 * @param apellidoCandidato apellido del candidato.
 * @param nombreCandidato   nombre del candidato.
 * @param tipoDocumento     tipo de documento de identidad.
 * @param nroDocumento      número de documento de identidad.
 * @param puntajeObtenido   puntaje promedio alcanzado; nulo si tiene evaluaciones
 *                          incompletas.
 * @param apto              indica si cumple todos los puntajes mínimos requeridos.
 * @param motivoNoApto      motivo de exclusión cuando {@code apto} es falso.
 */
public record DetalleOrdenMerito(
        Integer posicion,
        Long nroCandidato,
        String apellidoCandidato,
        String nombreCandidato,
        String tipoDocumento,
        String nroDocumento,
        BigDecimal puntajeObtenido,
        boolean apto,
        String motivoNoApto) {

    public DetalleOrdenMerito {
        Objects.requireNonNull(nroCandidato, "El número de candidato es obligatorio.");
    }
}