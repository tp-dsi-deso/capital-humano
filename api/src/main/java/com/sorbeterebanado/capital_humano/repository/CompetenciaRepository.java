package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.Competencia;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data de {@link Competencia}.
 */
public interface CompetenciaRepository extends JpaRepository<Competencia, Long> {
    /**
     * Busca una competencia activa por id (sin cargar sus factores).
     *
     * @param id id de la competencia.
     * @return la competencia, o vacío si no existe o está eliminada.
     */
    Optional<Competencia> findByIdAndEliminadoFalse(Long id);

    /**
     * Indica si existe una competencia activa con ese id.
     *
     * @param id id de la competencia.
     * @return {@code true} si existe y no está eliminada.
     */
    boolean existsByIdAndEliminadoFalse(Long id);

    /**
     * Lista las competencias activas ordenadas por nombre.
     *
     * @return competencias activas.
     */
    @Query("select c from Competencia c where c.eliminado = false order by lower(c.nombre), c.id")
    List<Competencia> buscarActivasOrdenadas();

    /**
     * Busca competencias activas cuyo nombre contiene el patrón, sin distinguir mayúsculas.
     *
     * @param patron patrón {@code LIKE} ya escapado (ver {@code Texto.patronContiene}).
     * @return competencias que coinciden, ordenadas por nombre.
     */
    @Query("""
            select c from Competencia c
            where c.eliminado = false and lower(c.nombre) like lower(:patron)
            order by lower(c.nombre), c.id
            """)
    List<Competencia> buscarActivasPorNombre(@Param("patron") String patron);

    /**
     * Verifica si hay una competencia activa con ese nombre exacto, sin distinguir mayúsculas.
     *
     * @param nombre nombre a verificar.
     * @return {@code true} si ya existe.
     */
    @Query("select count(c) > 0 from Competencia c where c.eliminado = false and lower(c.nombre) = lower(:nombre)")
    boolean existeActivaPorNombre(@Param("nombre") String nombre);

    /**
     * Igual que {@link #existeActivaPorNombre} pero ignora la competencia indicada.
     *
     * @param nombre nombre a verificar.
     * @param excluirId id de la competencia que se está modificando.
     * @return {@code true} si existe otra competencia activa con ese nombre.
     */
    @Query("""
            select count(c) > 0 from Competencia c
            where c.eliminado = false and lower(c.nombre) = lower(:nombre) and c.id <> :excluirId
            """)
    boolean existeActivaPorNombreExcluyendo(@Param("nombre") String nombre, @Param("excluirId") Long excluirId);

    /**
     * Toma un bloqueo de escritura ({@code SELECT ... FOR UPDATE}) sobre la fila de la competencia.
     * El bloqueo se libera al terminar.
     *
     * @param id id de la competencia.
     * @return la competencia bloqueada, o vacío si no existe o está eliminada.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Competencia c where c.id = :id and c.eliminado = false")
    Optional<Competencia> bloquearActivaPorId(@Param("id") Long id);

    /**
     * Realiza borrado lógico.
     *
     * @param id id de la competencia.
     * @return filas afectadas (1 si se dio de baja, 0 si no existía o ya estaba eliminada).
     */
    @Modifying(flushAutomatically = true)
    @Query("update Competencia c set c.eliminado = true where c.id = :id and c.eliminado = false")
    int marcarEliminada(@Param("id") Long id);
}
