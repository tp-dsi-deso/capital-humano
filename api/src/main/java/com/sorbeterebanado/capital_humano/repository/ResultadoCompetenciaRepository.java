package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.ResultadoCompetencia;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * Repositorio Spring Data de {@link ResultadoCompetencia}.
 */
public interface ResultadoCompetenciaRepository extends JpaRepository<ResultadoCompetencia, Long> {
    /**
     * Resultados de un cuestionario con competencia y resultados de factor (con el factor) cargados.
     *
     * @param cuestionarioId id del cuestionario.
     * @return resultados ordenados por nombre de competencia.
     */
    @Query("""
            select rc from ResultadoCompetencia rc
            join fetch rc.competencia c
            left join fetch rc.resultadosFactor rf left join fetch rf.factor
            where rc.cuestionario.id = :cuestionarioId
            order by lower(c.nombre), rc.id
            """)
    List<ResultadoCompetencia> buscarPorCuestionario(@Param("cuestionarioId") Long cuestionarioId);

    /**
     * Inicializa los resultados de factor (con el factor) de todos los resultados de
     * competencia de las evaluaciones indicadas; el resultado se ignora.
     *
     * @param ids ids de evaluaciones (no vacío).
     * @return resultados de competencia con factores inicializados.
     */
    @Query("""
            select rc from ResultadoCompetencia rc
            left join fetch rc.resultadosFactor rf left join fetch rf.factor
            where rc.cuestionario.evaluacion.id in :ids
            """)
    List<ResultadoCompetencia> cargarFactoresPorEvaluaciones(@Param("ids") Collection<Long> ids);
}
