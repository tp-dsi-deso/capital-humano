package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.repository.CompetenciaRepository;
import com.sorbeterebanado.capital_humano.repository.FactorRepository;
import com.sorbeterebanado.capital_humano.repository.spec.FactorSpecs;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.transaction.annotation.Propagation;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Factor}.
 */
@Repository
@Transactional(readOnly = true)
public class FactorDAO {
    private final FactorRepository repository;
    private final CompetenciaRepository competenciaRepository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository             repositorio de factores.
     * @param competenciaRepository  repositorio de competencias (solo para bloquear la fila en {@link #siguienteNroOrden}).
     */
    public FactorDAO(FactorRepository repository, CompetenciaRepository competenciaRepository) {
        this.repository = repository;
        this.competenciaRepository = competenciaRepository;
    }

    /**
     * Inserta un factor nuevo.
     *
     * @param factor entidad nueva, con {@code id} en {@code null}; se persiste junto con lo que la entidad mapee en cascada.
     * @return {@code true} si se insertó; {@code false} si el argumento es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Factor factor) {
        if (factor == null || factor.getId() != null) {
            return false;
        }
        repository.save(factor);
        return true;
    }

    /**
     * Actualiza un factor existente.
     *
     * @param factor entidad con {@code id} de un registro activo.
     * @return {@code true} si se actualizó; {@code false} en caso contrario.
     */
    @Transactional
    public boolean actualizar(Factor factor) {
        if (factor == null || factor.getId() == null || !repository.existsByIdAndEliminadoFalse(factor.getId())) {
            return false;
        }
        repository.save(factor);
        return true;
    }

    /**
     * Realiza orrado lógico.
     *
     * @param id id del registro.
     * @return {@code true} si se dio de baja; {@code false} si no existía o ya estaba eliminado.
     */
    @Transactional
    public boolean borrar(long id) {
        return repository.marcarEliminado(id) > 0;
    }

    /**
     * Busca un registro activo por id.
     *
     * @param id id del registro.
     * @return la entidad con su competencia cargada, o {@code null} si no existe o está eliminada.
     */
    public Factor buscarPorId(long id) {
        return repository.buscarActivoConCompetencia(id).orElse(null);
    }

    /**
     * Busca todos los factores activos con su competencia, listándolos ordenados por competencia y {@code nroOrden}.
     *
     * @return factores activos, en orden.
     */
    public Set<Factor> buscarTodos() {
        return new LinkedHashSet<>(repository.buscarActivosOrdenados());
    }

    /**
     * Busca los factores activos de una competencia, listándolos ordenados por {@code nroOrden} ascendente.
     *
     * @param competenciaId id de la competencia.
     * @return factores activos de la competencia, en orden.
     */
    public Set<Factor> buscarPorCompetencia(long competenciaId) {
        return new LinkedHashSet<>(repository.buscarActivosPorCompetencia(competenciaId));
    }

    /**
     * Búsqueda con filtros opcionales. Un filtro {@code null} o vacío no restringe.
     * Los textos buscan "contiene" sin distinguir mayúsculas. Solo busca factores activos.
     *
     * @param nombreCompetencia texto contenido en el nombre de la competencia.
     * @param nombreFactor      texto contenido en el nombre del factor.
     * @return factores que cumplen todos los filtros, ordenados por competencia y {@code nroOrden}.
     */
    public Set<Factor> buscarFactores(String nombreCompetencia, String nombreFactor) {
        return new LinkedHashSet<>(repository.findAll(FactorSpecs.filtros(nombreCompetencia, nombreFactor)));
    }

    /**
     * Verifica si ya existe un factor activo con ese nombre exacto (sin distinguir
     * mayúsculas) dentro de la competencia.
     *
     * @param nombre        nombre del factor (se ignoran espacios en los extremos).
     * @param competenciaId id de la competencia.
     * @return {@code true} si ya existe.
     */
    public boolean existeFactorActivo(String nombre, long competenciaId) {
        return nombre != null && repository.existeActivoPorNombreEnCompetencia(Texto.normalizar(nombre), competenciaId);
    }

    /**
     * Igual que {@link #existeFactorActivo(String, long)} pero ignora el factor que se
     * está modificando.
     *
     * @param nombre        nombre del factor.
     * @param competenciaId id de la competencia.
     * @param excluirId     id del factor a ignorar.
     * @return {@code true} si existe otro factor con ese nombre en la competencia.
     */
    public boolean existeFactorActivo(String nombre, long competenciaId, long excluirId) {
        return nombre != null && repository.existeActivoPorNombreEnCompetenciaExcluyendo(
                Texto.normalizar(nombre), competenciaId, excluirId);
    }

    /**
     * Calcula el siguiente {@code nroOrden} disponible de una competencia: máximo de
     * los factores activos más uno (1 si no hay).
     *
     * @param competenciaId id de la competencia.
     * @return el siguiente número de orden.
     * @throws EntityNotFoundException si la competencia no existe o está eliminada.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public int siguienteNroOrden(long competenciaId) {
        competenciaRepository.bloquearActivaPorId(competenciaId).orElseThrow(
                () -> new EntityNotFoundException("No existe una competencia activa con id " + competenciaId));
        return repository.maxNroOrdenActivo(competenciaId) + 1;
    }
}
