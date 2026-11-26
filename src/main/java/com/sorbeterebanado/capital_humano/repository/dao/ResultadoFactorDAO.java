package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.ResultadoFactor;
import com.sorbeterebanado.capital_humano.repository.ResultadoFactorRepository;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link ResultadoFactor}: puntaje de un cuestionario en un factor.
 */
@Repository
@Transactional(readOnly = true)
public class ResultadoFactorDAO {
    private final ResultadoFactorRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public ResultadoFactorDAO(ResultadoFactorRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta un resultado de factor.
     *
     * @param resultado resultado nuevo, con {@code id} en {@code null} y su resultado de competencia ya persistido.
     * @return {@code true} si se insertó; {@code false} si es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(ResultadoFactor resultado) {
        if (resultado == null || resultado.getId() != null) {
            return false;
        }
        repository.save(resultado);
        return true;
    }

    /**
     * Busca resultados de factor de un resultado de competencia, con el factor cargado.
     *
     * @param resultadoCompetenciaId id del resultado de competencia.
     * @return resultados ordenados por {@code nroOrden} del factor.
     */
    public Set<ResultadoFactor> buscarPorResultadoCompetencia(long resultadoCompetenciaId) {
        return new LinkedHashSet<>(repository.buscarPorResultadoCompetencia(resultadoCompetenciaId));
    }
}
