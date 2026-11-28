package com.sorbeterebanado.capital_humano.repository.spec;

import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.repository.util.Joins;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;

/**
 * Specifications de {@link Factor}. Solo agregan los predicados que tienen valor.
 */
public final class FactorSpecs {
    private FactorSpecs() {
    }

    /**
     * Filtros de la gestión de factores: factores activos con la competencia
     * cargada, ordenados por competencia y {@code nroOrden}.
     *
     * @param nombreCompetencia texto contenido en el nombre de la competencia; vacío no filtra.
     * @param nombreFactor      texto contenido en el nombre del factor; vacío no filtra.
     * @return la especificación combinada.
     */
    public static Specification<Factor> filtros(String nombreCompetencia, String nombreFactor) {
        return (root, query, cb) -> {
            var predicados = new ArrayList<Predicate>();
            predicados.add(cb.isFalse(root.get("eliminado")));
            Join<Factor, Competencia> competencia = Joins.unir(root, "competencia", query);
            if (!Texto.esVacio(nombreCompetencia)) {
                predicados.add(contiene(cb, competencia.get("nombre"), nombreCompetencia));
            }
            if (!Texto.esVacio(nombreFactor)) {
                predicados.add(contiene(cb, root.get("nombre"), nombreFactor));
            }
            if (!Joins.esConteo(query)) {
                query.orderBy(cb.asc(cb.lower(competencia.get("nombre"))),
                        cb.asc(root.get("nroOrden")), cb.asc(root.get("id")));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }

    private static Predicate contiene(CriteriaBuilder cb, Expression<String> campo, String texto) {
        return cb.like(cb.lower(campo), cb.lower(cb.literal(Texto.patronContiene(texto))));
    }
}
