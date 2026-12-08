package com.sorbeterebanado.capital_humano.repository.spec;

import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.repository.util.EstadosCuestionario;
import com.sorbeterebanado.capital_humano.repository.util.Joins;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;

/**
 * Specifications de {@link Candidato}. Solo agregan los predicados que tienen valor.
 */
public final class CandidatoSpecs {
    private CandidatoSpecs() {
    }

    /**
     * Filtros de {@code buscarCandidatos}: candidatos activos ordenados por apellido y nombre.
     *
     * @param nroCandidato   nro del candidato; {@code null} no filtra.
     * @param apellido       texto contenido en el apellido (sin distinguir mayúsculas); vacío no filtra.
     * @param nombre         texto contenido en el nombre (sin distinguir mayúsculas); vacío no filtra.
     * @param soloEvaluables si es {@code true}, excluye a los que tienen un cuestionario ACTIVO o EN_PROCESO.
     * @return la especificación combinada.
     */
    public static Specification<Candidato> filtros(Long nroCandidato, String apellido, String nombre,
            boolean soloEvaluables) {
        return (root, query, cb) -> {
            var predicados = new ArrayList<Predicate>();
            predicados.add(cb.isFalse(root.get("eliminado")));
            if (nroCandidato != null) {
                predicados.add(cb.equal(root.get("nro"), nroCandidato));
            }
            if (!Texto.esVacio(apellido)) {
                predicados.add(contiene(cb, root.get("apellido"), apellido));
            }
            if (!Texto.esVacio(nombre)) {
                predicados.add(contiene(cb, root.get("nombre"), nombre));
            }
            if (soloEvaluables) {
                Subquery<Long> abiertos = query.subquery(Long.class);
                Root<Cuestionario> cuestionario = abiertos.from(Cuestionario.class);
                abiertos.select(cuestionario.<Long>get("id")).where(
                        cb.equal(cuestionario.get("candidato").get("nro"), root.get("nro")),
                        cuestionario.get("estado").in(EstadosCuestionario.ABIERTOS));
                predicados.add(cb.not(cb.exists(abiertos)));
            }
            if (!Joins.esConteo(query)) {
                query.orderBy(cb.asc(cb.lower(root.get("apellido"))), cb.asc(cb.lower(root.get("nombre"))),
                        cb.asc(root.get("nro")));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }

    private static Predicate contiene(CriteriaBuilder cb, Expression<String> campo, String texto) {
        return cb.like(cb.lower(campo), cb.lower(cb.literal(Texto.patronContiene(texto))));
    }
}
