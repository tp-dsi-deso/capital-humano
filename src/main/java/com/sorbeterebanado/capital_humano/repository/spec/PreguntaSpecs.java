package com.sorbeterebanado.capital_humano.repository.spec;

import com.sorbeterebanado.capital_humano.domain.BloquePreguntas;
import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoUsoPregunta;
import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.domain.Pregunta;
import com.sorbeterebanado.capital_humano.repository.util.EstadosCuestionario;
import com.sorbeterebanado.capital_humano.repository.util.Joins;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Set;

/**
 * Specifications de {@link Pregunta}: filtros opcionales por texto y por estado de
 * uso ({@link EstadoUsoPregunta}) calculado con subconsultas {@code EXISTS}.
 */
public final class PreguntaSpecs {
    private PreguntaSpecs() {
    }

    /**
     * Filtros de {@code buscarPreguntas} (CU 20): preguntas activas con factor y
     * competencia cargados, ordenadas por competencia, factor y nombre.
     *
     * @param nombreCompetencia texto contenido en el nombre de la competencia; vacío no filtra.
     * @param nombreFactor      texto contenido en el nombre del factor; vacío no filtra.
     * @param nombrePregunta    texto contenido en el nombre de la pregunta; vacío no filtra.
     * @param estadosUso        estados de uso a incluir; {@code null}, vacío o los tres estados no filtra.
     * @return la especificación combinada.
     */
    public static Specification<Pregunta> filtros(String nombreCompetencia, String nombreFactor,
            String nombrePregunta, Set<EstadoUsoPregunta> estadosUso) {
        return (root, query, cb) -> {
            var predicados = new ArrayList<Predicate>();
            predicados.add(cb.isFalse(root.get("eliminado")));
            Join<Pregunta, Factor> factor = Joins.unir(root, "factor", query);
            Join<Factor, Competencia> competencia = Joins.unir(factor, "competencia", query);
            if (!Texto.esVacio(nombreCompetencia)) {
                predicados.add(contiene(cb, competencia.get("nombre"), nombreCompetencia));
            }
            if (!Texto.esVacio(nombreFactor)) {
                predicados.add(contiene(cb, factor.get("nombre"), nombreFactor));
            }
            if (!Texto.esVacio(nombrePregunta)) {
                predicados.add(contiene(cb, root.get("nombre"), nombrePregunta));
            }
            if (estadosUso != null && !estadosUso.isEmpty()
                    && estadosUso.size() < EstadoUsoPregunta.values().length) {
                predicados.add(porEstadoUso(estadosUso, root, query, cb));
            }
            if (!Joins.esConteo(query)) {
                query.orderBy(cb.asc(cb.lower(competencia.get("nombre"))), cb.asc(factor.get("nroOrden")),
                        cb.asc(cb.lower(root.get("nombre"))), cb.asc(root.get("id")));
            }
            return cb.and(predicados.toArray(Predicate[]::new));
        };
    }

    private static Predicate porEstadoUso(Set<EstadoUsoPregunta> estados, Root<Pregunta> root,
            CriteriaQuery<?> query, CriteriaBuilder cb) {
        var alternativas = new ArrayList<Predicate>();
        if (estados.contains(EstadoUsoPregunta.BLOQUEADA)) {
            alternativas.add(usadaEn(EstadosCuestionario.CERRADOS, root, query, cb));
        }
        if (estados.contains(EstadoUsoPregunta.EN_CURSO)) {
            alternativas.add(cb.and(
                    cb.not(usadaEn(EstadosCuestionario.CERRADOS, root, query, cb)),
                    usadaEn(EstadosCuestionario.ABIERTOS, root, query, cb)));
        }
        if (estados.contains(EstadoUsoPregunta.LIBRE)) {
            alternativas.add(cb.and(
                    cb.not(usadaEn(EstadosCuestionario.CERRADOS, root, query, cb)),
                    cb.not(usadaEn(EstadosCuestionario.ABIERTOS, root, query, cb))));
        }
        return cb.or(alternativas.toArray(Predicate[]::new));
    }

    /**
     * {@code EXISTS} de un bloque que contiene la pregunta y pertenece a un
     * cuestionario en alguno de los estados dados.
     */
    private static Predicate usadaEn(Set<EstadoCuestionario> estados, Root<Pregunta> root,
            CriteriaQuery<?> query, CriteriaBuilder cb) {
        Subquery<Long> sub = query.subquery(Long.class);
        Root<BloquePreguntas> bloque = sub.from(BloquePreguntas.class);
        Join<BloquePreguntas, Pregunta> pregunta = bloque.join("preguntas");
        sub.select(bloque.<Long>get("id")).where(
                cb.equal(pregunta.get("id"), root.get("id")),
                bloque.get("cuestionario").get("estado").in(estados));
        return cb.exists(sub);
    }

    private static Predicate contiene(CriteriaBuilder cb, Expression<String> campo, String texto) {
        return cb.like(cb.lower(campo), cb.lower(cb.literal(Texto.patronContiene(texto))));
    }
}
