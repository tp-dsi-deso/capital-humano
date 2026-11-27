package com.sorbeterebanado.capital_humano.exportacion;

import java.util.Objects;

/**
 * Detalle individual de la clave de ingreso asignada a un candidato dentro de
 * una evaluación.
 *
 * @param nroCandidato      identificador del candidato.
 * @param apellidoCandidato apellido del candidato.
 * @param nombreCandidato   nombre del candidato.
 * @param tipoDocumento     tipo de documento de identidad.
 * @param nroDocumento      número de documento de identidad.
 * @param claveAcceso       clave aleatoria asignada al cuestionario.
 */
public record DetalleClaveCandidato(
        Long nroCandidato,
        String apellidoCandidato,
        String nombreCandidato,
        String tipoDocumento,
        String nroDocumento,
        String claveAcceso) {

    public DetalleClaveCandidato {
        Objects.requireNonNull(nroCandidato, "El número de candidato es obligatorio.");
        if (claveAcceso == null || claveAcceso.isBlank()) {
            throw new IllegalArgumentException("La clave de acceso es obligatoria.");
        }
    }
}