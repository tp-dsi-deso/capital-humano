package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.PuestoCompetencia;
import com.sorbeterebanado.capital_humano.domain.PuestoCompetenciaId;
import com.sorbeterebanado.capital_humano.repository.PuestoCompetenciaRepository;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link PuestoCompetencia}.
 */
@Repository
@Transactional(readOnly = true)
public class PuestoCompetenciaDAO {
    private final PuestoCompetenciaRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public PuestoCompetenciaDAO(PuestoCompetenciaRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta un requisito nuevo.
     *
     * @param requisito entidad nueva, con {@code id} en {@code null}.
     * @return {@code true} si se insertó; {@code false} si el argumento es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(PuestoCompetencia requisito) {
        if (requisito == null || requisito.getPuesto() == null || requisito.getCompetencia() == null) {
            return false;
        }
        Long puestoId = requisito.getPuesto().getId();
        Long competenciaId = requisito.getCompetencia().getId();

        if (puestoId == null || competenciaId == null || repository.existsByPuestoIdAndCompetenciaId(puestoId, competenciaId)) {
            return false;
        }

        if (requisito.getId() == null) {
            requisito.setId(new PuestoCompetenciaId(puestoId, competenciaId));
        }

        repository.save(requisito);
        return true;
    }

    /**
     * Actualiza un requisito existente.
     *
     * @param requisito entidad con {@code id} de un registro existente.
     * @return {@code true} si se actualizó; {@code false} en caso contrario.
     */
    @Transactional
    public boolean actualizar(PuestoCompetencia requisito) {
        if (requisito == null || requisito.getId() == null || !repository.existsById(requisito.getId())) {
            return false;
        }
        repository.save(requisito);
        return true;
    }

    /**
     * Elimina un requisito (borrado físico).
     *
     * @param id id del registro.
     * @return {@code true} si se eliminó; {@code false} si no existía.
     */
    @Transactional
    public boolean borrar(PuestoCompetenciaId id) {
        if (id == null) return false;
        return repository.eliminarPorId(id) > 0;
    }

    /**
     * Busca un requisito por id.
     *
     * @param id id del registro.
     * @return la entidad con su competencia ya cargada, o {@code null} si no existe.
     */
    public PuestoCompetencia buscarPorId(PuestoCompetenciaId id) {
        if (id == null) return null;
        return repository.buscarConCompetenciaPorId(id).orElse(null);
    }

    /**
     * Busca los requisitos de un puesto, incluidos los de competencias dadas de baja.
     *
     * @param puestoId id del puesto.
     * @return requisitos con su competencia cargada, ordenados por nombre de competencia; vacío si el puesto no tiene.
     */
    public Set<PuestoCompetencia> buscarPorPuesto(long puestoId) {
        return new LinkedHashSet<>(repository.buscarPorPuesto(puestoId));
    }

    /**
     * Busca el requisito de una competencia en un puesto.
     *
     * @param puestoId      id del puesto.
     * @param competenciaId id de la competencia.
     * @return la entidad con su competencia ya cargada, o {@code null} si el puesto no requiere esa competencia.
     */
    public PuestoCompetencia buscarPorPuestoYCompetencia(long puestoId, long competenciaId) {
        return repository.buscarPorPuestoYCompetencia(puestoId, competenciaId).orElse(null);
    }

    /**
     * Verifica si el puesto ya requiere la competencia.
     *
     * @param puestoId id del puesto.
     * @param competenciaId id de la competencia.
     * @return {@code true} si ya existe el requisito.
     */
    public boolean existeRequisito(long puestoId, long competenciaId) {
        return repository.existsByPuestoIdAndCompetenciaId(puestoId, competenciaId);
    }
}
