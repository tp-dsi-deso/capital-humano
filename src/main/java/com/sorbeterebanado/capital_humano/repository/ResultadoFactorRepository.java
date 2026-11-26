package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.ResultadoFactor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * Repositorio Spring Data de {@link ResultadoFactor}.
 */
public interface ResultadoFactorRepository extends JpaRepository<ResultadoFactor, Long> {
    /**
     * Resultados de factor de un resultado de competencia, con el factor cargado.
     *
     * @param resultadoCompetenciaId id del resultado de competencia.
     * @return resultados ordenados por {@code nroOrden} del factor.
     */
    @Query("""
            select rf from ResultadoFactor rf join fetch rf.factor f
            where rf.resultadoCompetencia.id = :resultadoCompetenciaId
            order by f.nroOrden, rf.id
            """)
    List<ResultadoFactor> buscarPorResultadoCompetencia(@Param("resultadoCompetenciaId") Long resultadoCompetenciaId);
}
