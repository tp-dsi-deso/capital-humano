package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.repository.CompetenciaRepository;
import com.sorbeterebanado.capital_humano.repository.util.Texto;
import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Competencia}. Las consultas ignoran las competencias con borrado
 * lógico. Los nombres se comparan sin distinguir mayúsculas.
 */
@Repository
@Transactional(readOnly = true)
public class CompetenciaDAO {
    private final CompetenciaRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public CompetenciaDAO(CompetenciaRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta una competencia nueva.
     *
     * @param competencia entidad nueva, con {@code id} en {@code null}; se persiste junto con lo que la
     * entidad mapee en cascada.
     * @return {@code true} si se insertó; {@code false} si el argumento es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Competencia competencia) {
        if (competencia == null || competencia.getId() != null) {
            return false;
        }
        repository.save(competencia);
        return true;
    }

    /**
     * Actualiza una competencia existente.
     *
     * @param competencia entidad con {@code id} de un registro activo.
     * @return {@code true} si se actualizó; {@code false} en caso contrario.
     */
    @Transactional
    public boolean actualizar(Competencia competencia) {
        if (competencia == null || competencia.getId() == null || !repository.existsByIdAndEliminadoFalse(competencia.getId())) {
            return false;
        }
        repository.save(competencia);
        return true;
    }

    /**
     * Realiza el borrado lógico.
     *
     * @param id id del registro.
     * @return {@code true} si se dio de baja; {@code false} si no existía o ya estaba eliminado.
     */
    @Transactional
    public boolean borrar(long id) {
        return repository.marcarEliminada(id) > 0;
    }

    /**
     * Busca un registro activo por id.
     *
     * @param id id del registro.
     * @return la entidad (sin sus factores cargados), o {@code null} si no existe.
     */
    public Competencia buscarPorId(long id) {
        return repository.findByIdAndEliminadoFalse(id).orElse(null);
    }

    /**
     * Lista las competencias activas ordenadas por nombre.
     *
     * @return competencias activas, en orden.
     */
    public Set<Competencia> buscarTodos() {
        return new LinkedHashSet<>(repository.buscarActivasOrdenadas());
    }

    /**
     * Busca competencias activas cuyo nombre contiene el texto, sin distinguir mayúsculas.
     *
     * @param nombre texto a buscar; {@code null} o vacío devuelve todas las activas.
     * @return competencias que coinciden, ordenadas por nombre.
     */
    public Set<Competencia> buscarPorNombre(String nombre) {
        return new LinkedHashSet<>(repository.buscarActivasPorNombre(Texto.patronContiene(nombre)));
    }

    /**
     * Verifica si existe una competencia activa con ese nombre exacto, sin distinguir mayúsculas.
     *
     * @param nombre nombre a verificar (se ignoran espacios en los extremos).
     * @return {@code true} si ya existe.
     */
    public boolean existeCompetenciaActivaPorNombre(String nombre) {
        return nombre != null && repository.existeActivaPorNombre(Texto.normalizar(nombre));
    }

    /**
     * Igual que {@link #existeCompetenciaActivaPorNombre(String)} pero ignora la
     * competencia que se está modificando.
     *
     * @param nombre    nombre a verificar.
     * @param excluirId id de la competencia a ignorar.
     * @return {@code true} si existe otra competencia activa con ese nombre.
     */
    public boolean existeCompetenciaActivaPorNombre(String nombre, long excluirId) {
        return nombre != null && repository.existeActivaPorNombreExcluyendo(Texto.normalizar(nombre), excluirId);
    }
}
