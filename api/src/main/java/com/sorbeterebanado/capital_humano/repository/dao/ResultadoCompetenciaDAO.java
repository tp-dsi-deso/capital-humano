package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.ResultadoCompetencia;
import com.sorbeterebanado.capital_humano.repository.ResultadoCompetenciaRepository;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link ResultadoCompetencia}: puntaje de un cuestionario en cada competencia.
 */
@Repository
@Transactional(readOnly = true)
public class ResultadoCompetenciaDAO {
    private final ResultadoCompetenciaRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public ResultadoCompetenciaDAO(ResultadoCompetenciaRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta un resultado de competencia junto con sus resultados de factor.
     *
     * @param resultado resultado nuevo, con {@code id} en {@code null}.
     * @return {@code true} si se insertó; {@code false} si es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(ResultadoCompetencia resultado) {
        if (resultado == null || resultado.getId() != null) {
            return false;
        }
        repository.save(resultado);
        return true;
    }

    /**
     * Persiste en lote los resultados calculados al finalizar un cuestionario,
     * con sus resultados de factor en cascada.
     * Es todo o nada: si algún resultado ya tiene {@code id} no se inserta ninguno.
     *
     * @param resultados resultados nuevos.
     * @return {@code true} si se insertaron; {@code false} si el conjunto es {@code null},
     * vacío o contiene algún resultado ya persistido.
     */
    @Transactional
    public boolean insertarLote(Set<ResultadoCompetencia> resultados) {
        if (resultados == null || resultados.isEmpty()
                || resultados.stream().anyMatch(r -> r == null || r.getId() != null)) {
            return false;
        }
        repository.saveAll(resultados);
        repository.flush();
        return true;
    }

    /**
     * Busca resultados de un cuestionario con competencia y resultados de factor (con su factor) cargados.
     *
     * @param cuestionarioId id del cuestionario.
     * @return resultados ordenados por nombre de competencia.
     */
    public Set<ResultadoCompetencia> buscarPorCuestionario(long cuestionarioId) {
        return new LinkedHashSet<>(repository.buscarPorCuestionario(cuestionarioId));
    }
}
