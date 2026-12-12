
package com.sorbeterebanado.capital_humano.dto;

/**
 * Datos de una opción de respuesta generada mediante
 * inteligencia artificial.
 *
 * @param orden número de orden de la opción.
 * @param descripcion contenido de la opción de respuesta.
 * @param ponderacion puntaje asignado a la opción.
 */
public record OpcionPonderadaGeneracionIAResponseDTO(
        Integer orden,
        String descripcion,
        Integer ponderacion
) {
}

