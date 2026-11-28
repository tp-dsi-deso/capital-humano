package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.Pregunta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data de {@link Pregunta}. La búsqueda multicriterio
 * usa {@link JpaSpecificationExecutor} (ver {@code PreguntaSpecs}).
 */
public interface PreguntaRepository extends JpaRepository<Pregunta, Long>, JpaSpecificationExecutor<Pregunta> {
    /**
     * Indica si existe una pregunta activa con ese id.
     *
     * @param id id de la pregunta.
     * @return {@code true} si existe y no está eliminada.
     */
    boolean existsByIdAndEliminadoFalse(Long id);

    /**
     * Busca una pregunta activa con su factor, la competencia del factor y sus
     * opciones ordenadas por {@code ordenVisualizacion}.
     *
     * @param id id de la pregunta.
     * @return la pregunta con el detalle inicializado, o vacío.
     */
    @Query("""
            select p from Pregunta p
            join fetch p.factor f
            join fetch f.competencia
            left join fetch p.opciones o
            where p.id = :id and p.eliminado = false
            order by o.ordenVisualizacion asc
            """)
    Optional<Pregunta> buscarActivaConDetalle(@Param("id") Long id);

    /**
     * Busca todas las preguntas activas, listándolas con su factor y competencia, ordenadas por competencia, factor y nombre.
     *
     * @return preguntas activas.
     */
    @Query("""
            select p from Pregunta p
            join fetch p.factor f
            join fetch f.competencia c
            where p.eliminado = false
            order by lower(c.nombre), f.nroOrden, lower(p.nombre), p.id
            """)
    List<Pregunta> buscarActivasOrdenadas();

    /**
     * Busca las preguntas activas de un factor, listándolas ordenadas por nombre.
     *
     * @param factorId id del factor.
     * @return preguntas activas del factor.
     */
    @Query("""
            select p from Pregunta p
            where p.factor.id = :factorId and p.eliminado = false
            order by lower(p.nombre), p.id
            """)
    List<Pregunta> buscarActivasPorFactor(@Param("factorId") Long factorId);

    /**
     * Verifica si hay una pregunta activa con ese nombre exacto (sin distinguir mayúsculas).
     *
     * @param nombre nombre a verificar.
     * @return {@code true} si ya existe.
     */
    @Query("select count(p) > 0 from Pregunta p where p.eliminado = false and lower(p.nombre) = lower(:nombre)")
    boolean existeActivaPorNombre(@Param("nombre") String nombre);

    /**
     * Igual que {@link #existeActivaPorNombre} pero ignora la pregunta indicada.
     *
     * @param nombre    nombre a verificar.
     * @param excluirId id de la pregunta que se está modificando.
     * @return {@code true} si existe otra pregunta activa con ese nombre.
     */
    @Query("""
            select count(p) > 0 from Pregunta p
            where p.eliminado = false and lower(p.nombre) = lower(:nombre) and p.id <> :excluirId
            """)
    boolean existeActivaPorNombreExcluyendo(@Param("nombre") String nombre, @Param("excluirId") Long excluirId);

    /**
     * Verifica si hay una pregunta activa con ese enunciado exacto (sin distinguir mayúsculas).
     *
     * @param enunciado enunciado a verificar.
     * @return {@code true} si ya existe.
     */
    @Query("select count(p) > 0 from Pregunta p where p.eliminado = false and lower(p.enunciado) = lower(:enunciado)")
    boolean existeActivaPorEnunciado(@Param("enunciado") String enunciado);

    /**
     * Igual que {@link #existeActivaPorEnunciado} pero ignora la pregunta indicada.
     *
     * @param enunciado enunciado a verificar.
     * @param excluirId id de la pregunta que se está modificando.
     * @return {@code true} si existe otra pregunta activa con ese enunciado.
     */
    @Query("""
            select count(p) > 0 from Pregunta p
            where p.eliminado = false and lower(p.enunciado) = lower(:enunciado) and p.id <> :excluirId
            """)
    boolean existeActivaPorEnunciadoExcluyendo(@Param("enunciado") String enunciado,
            @Param("excluirId") Long excluirId);

    /**
     * De las preguntas indicadas, devuelve los ids de las que fueron asignadas a un
     * bloque de algún cuestionario en alguno de los estados dados.
     *
     * @param ids     ids de preguntas a consultar (no vacío).
     * @param estados estados de cuestionario a considerar (no vacío).
     * @return ids de preguntas usadas, sin repetir.
     */
    @Query("""
            select distinct p.id from BloquePreguntas b join b.preguntas p
            where p.id in :ids and b.cuestionario.estado in :estados
            """)
    List<Long> buscarIdsUsadasEnEstados(@Param("ids") Collection<Long> ids,
            @Param("estados") Collection<EstadoCuestionario> estados);

    /**
     * Realiza borrado lógico.
     *
     * @param id id de la pregunta.
     * @return filas afectadas (1 si se dio de baja, 0 si no existía o ya estaba eliminada).
     */
    @Modifying(flushAutomatically = true)
    @Query("update Pregunta p set p.eliminado = true where p.id = :id and p.eliminado = false")
    int marcarEliminada(@Param("id") Long id);
}
