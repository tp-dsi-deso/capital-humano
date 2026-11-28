package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.Factor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data de {@link Factor}. La búsqueda por filtros
 * opcionales usa {@link JpaSpecificationExecutor} (ver {@code FactorSpecs}).
 */
public interface FactorRepository extends JpaRepository<Factor, Long>, JpaSpecificationExecutor<Factor> {
    /**
     * Indica si existe un factor activo con ese id.
     *
     * @param id id del factor.
     * @return {@code true} si existe y no está eliminado.
     */
    boolean existsByIdAndEliminadoFalse(Long id);

    /**
     * Busca un factor activo con su competencia.
     *
     * @param id id del factor.
     * @return el factor con competencia inicializada, o vacío.
     */
    @Query("select f from Factor f join fetch f.competencia where f.id = :id and f.eliminado = false")
    Optional<Factor> buscarActivoConCompetencia(@Param("id") Long id);

    /**
     * Lista todos los factores activos con su competencia, ordenados por competencia y {@code nroOrden}.
     *
     * @return factores activos.
     */
    @Query("""
            select f from Factor f join fetch f.competencia c
            where f.eliminado = false
            order by lower(c.nombre), f.nroOrden, f.id
            """)
    List<Factor> buscarActivosOrdenados();

    /**
     * Lista los factores activos de una competencia ordenados por {@code nroOrden} ascendente.
     *
     * @param competenciaId id de la competencia.
     * @return factores activos de la competencia.
     */
    @Query("""
            select f from Factor f join fetch f.competencia
            where f.competencia.id = :competenciaId and f.eliminado = false
            order by f.nroOrden, f.id
            """)
    List<Factor> buscarActivosPorCompetencia(@Param("competenciaId") Long competenciaId);

    /**
     * Verifica si hay un factor activo con ese nombre exacto (sin distinguir
     * mayúsculas) dentro de la competencia.
     *
     * @param nombre        nombre del factor.
     * @param competenciaId id de la competencia.
     * @return {@code true} si ya existe.
     */
    @Query("""
            select count(f) > 0 from Factor f
            where f.eliminado = false and f.competencia.id = :competenciaId and lower(f.nombre) = lower(:nombre)
            """)
    boolean existeActivoPorNombreEnCompetencia(@Param("nombre") String nombre,
            @Param("competenciaId") Long competenciaId);

    /**
     * Igual que {@link #existeActivoPorNombreEnCompetencia} pero ignora el factor
     * indicado.
     *
     * @param nombre        nombre del factor.
     * @param competenciaId id de la competencia.
     * @param excluirId     id del factor que se está modificando.
     * @return {@code true} si existe otro factor con ese nombre en la competencia.
     */
    @Query("""
            select count(f) > 0 from Factor f
            where f.eliminado = false and f.competencia.id = :competenciaId and lower(f.nombre) = lower(:nombre)
              and f.id <> :excluirId
            """)
    boolean existeActivoPorNombreEnCompetenciaExcluyendo(@Param("nombre") String nombre,
            @Param("competenciaId") Long competenciaId, @Param("excluirId") Long excluirId);

    /**
     * Obtiene mayor {@code nroOrden} entre los factores activos de la competencia.
     *
     * @param competenciaId id de la competencia.
     * @return el máximo, o 0 si la competencia no tiene factores activos.
     */
    @Query("select coalesce(max(f.nroOrden), 0) from Factor f where f.competencia.id = :competenciaId and f.eliminado = false")
    Integer maxNroOrdenActivo(@Param("competenciaId") Long competenciaId);

    /**
     * Realiza borrado lógico.
     *
     * @param id id del factor.
     * @return filas afectadas (1 si se dio de baja, 0 si no existía o ya estaba eliminado).
     */
    @Modifying(flushAutomatically = true)
    @Query("update Factor f set f.eliminado = true where f.id = :id and f.eliminado = false")
    int marcarEliminado(@Param("id") Long id);
}
