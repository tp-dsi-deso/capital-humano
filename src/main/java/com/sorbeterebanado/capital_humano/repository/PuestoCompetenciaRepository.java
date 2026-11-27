package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.PuestoCompetencia;
import com.sorbeterebanado.capital_humano.domain.PuestoCompetenciaId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data de {@link PuestoCompetencia} (requisito de competencia de un puesto, con su puntaje mínimo).
 */
public interface PuestoCompetenciaRepository extends JpaRepository<PuestoCompetencia, PuestoCompetenciaId> {
    /**
     * Busca un requisito trayendo en la misma consulta su competencia.
     *
     * @param id id del requisito.
     * @return el requisito con la competencia inicializada, o vacío.
     */
    @Query("select pc from PuestoCompetencia pc join fetch pc.competencia where pc.id = :id")
    Optional<PuestoCompetencia> buscarConCompetenciaPorId(@Param("id") PuestoCompetenciaId id);

    /**
     * Busca requisitos de un puesto con la competencia de cada uno.
     *
     * @param puestoId id del puesto.
     * @return requisitos ordenados por nombre de competencia.
     */
    @Query("""
            select pc from PuestoCompetencia pc
            join fetch pc.competencia c
            where pc.puesto.id = :puestoId
            order by lower(c.nombre), c.id
            """)
    List<PuestoCompetencia> buscarPorPuesto(@Param("puestoId") Long puestoId);

    /**
     * Busca el requisito de una competencia en un puesto.
     *
     * @param puestoId id del puesto.
     * @param competenciaId id de la competencia.
     * @return el requisito con la competencia inicializada, o vacío.
     */
    @Query("""
            select pc from PuestoCompetencia pc join fetch pc.competencia
            where pc.puesto.id = :puestoId and pc.competencia.id = :competenciaId
            """)
    Optional<PuestoCompetencia> buscarPorPuestoYCompetencia(@Param("puestoId") Long puestoId,
            @Param("competenciaId") Long competenciaId);

    /**
     * Indica si el puesto ya requiere esa competencia.
     *
     * @param puestoId      id del puesto.
     * @param competenciaId id de la competencia.
     * @return {@code true} si existe el requisito.
     */
    boolean existsByPuestoIdAndCompetenciaId(Long puestoId, Long competenciaId);

    /**
     * Elimina un requisito (borrado físico: la entidad no tiene baja lógica).
     *
     * @param id id del requisito.
     * @return filas afectadas (1 si se eliminó, 0 si no existía).
     */
    @Modifying(flushAutomatically = true)
    @Query("delete from PuestoCompetencia pc where pc.id = :id")
    int eliminarPorId(@Param("id") PuestoCompetenciaId id);
}
