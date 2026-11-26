package com.sorbeterebanado.capital_humano.repository.util;

import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Fetch;
import jakarta.persistence.criteria.From;
import jakarta.persistence.criteria.Join;

/**
 * Utilidades para Specifications: une una asociación trayéndola en la misma consulta (fetch join).
 */
public final class Joins {
    private Joins() {
    }

    /**
     * Une una asociación {@code ManyToOne}.
     *
     * @param origen   raíz o join desde el que se une.
     * @param atributo nombre del atributo de la asociación.
     * @param query    consulta que se está armando.
     * @param <O>      tipo de origen.
     * @param <T>      tipo destino.
     * @return el join resultante.
     */
    @SuppressWarnings("unchecked") // Esto fue recomendado por la IA para que el compilador no
                                   // muestre advertencias (pensando que un casteo es inseguro).
    public static <O, T> Join<O, T> unir(From<?, O> origen, String atributo, CriteriaQuery<?> query) {
        if (esConteo(query)) {
            return origen.join(atributo);
        }
        Fetch<O, T> fetch = origen.fetch(atributo);
        return (Join<O, T>) fetch;
    }

    /**
     * Indica si la consulta es un conteo (paginación)
     * (donde no se puede ordenar ni hacer fetch).
     *
     * @param query consulta en armado.
     * @return {@code true} si el tipo de resultado es {@code Long}.
     */
    public static boolean esConteo(CriteriaQuery<?> query) {
        return Long.class.equals(query.getResultType()) || long.class.equals(query.getResultType());
    }
}
