package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.repository.projection.DisponibilidadFactor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data de {@link Puesto}. Las búsquedas con
 * filtros opcionales usan {@link JpaSpecificationExecutor} (ver {@code PuestoSpecs}).
 */
public interface PuestoRepository extends JpaRepository<Puesto, Long>, JpaSpecificationExecutor<Puesto> {
    /**
     * Indica si existe un puesto activo con ese id.
     *
     * @param id id del puesto.
     * @return {@code true} si existe y no está eliminado.
     */
    boolean existsByIdAndEliminadoFalse(Long id);

    /**
     * Busca un puesto activo trayendo en la misma consulta su empresa y sus
     * requisitos ({@code PuestoCompetencia}) con la competencia de cada uno.
     * Los requisitos de competencias dadas de baja se devuelven igual.
     *
     * @param id id del puesto.
     * @return el puesto con empresa y requisitos inicializados, o vacío.
     */
    @Query("""
            select p from Puesto p
            join fetch p.empresa
            left join fetch p.competencias pc
            left join fetch pc.competencia
            where p.id = :id and p.eliminado = false
            """)
    Optional<Puesto> buscarActivoConRequisitos(@Param("id") Long id);

    /**
     * Lista todos los puestos activos con su empresa, ordenados por nombre.
     *
     * @return puestos activos.
     */
    @Query("select p from Puesto p join fetch p.empresa where p.eliminado = false order by lower(p.nombre), p.id")
    List<Puesto> buscarActivosOrdenados();

    /**
     * Busca puestos activos cuyo nombre contiene el patrón, sin distinguir mayúsculas.
     *
     * @param patron patrón {@code LIKE} ya escapado (ver {@code Texto.patronContiene}).
     * @return puestos que coinciden, ordenados por nombre.
     */
    @Query("""
            select p from Puesto p join fetch p.empresa
            where p.eliminado = false and lower(p.nombre) like lower(:patron)
            order by lower(p.nombre), p.id
            """)
    List<Puesto> buscarActivosPorNombre(@Param("patron") String patron);

    /**
     * Verifica si hay un puesto activo con ese nombre exacto (sin distinguir mayúsculas) en la empresa.
     *
     * @param nombre    nombre del puesto.
     * @param empresaId id de la empresa.
     * @return {@code true} si ya existe.
     */
    @Query("""
            select count(p) > 0 from Puesto p
            where p.eliminado = false and p.empresa.id = :empresaId and lower(p.nombre) = lower(:nombre)
            """)
    boolean existeActivoPorNombreYEmpresa(@Param("nombre") String nombre, @Param("empresaId") Long empresaId);

    /**
     * Igual que {@link #existeActivoPorNombreYEmpresa} pero ignora al puesto indicado.
     *
     * @param nombre    nombre del puesto.
     * @param empresaId id de la empresa.
     * @param excluirId id del puesto que se está modificando.
     * @return {@code true} si existe otro puesto con ese nombre en la empresa.
     */
    @Query("""
            select count(p) > 0 from Puesto p
            where p.eliminado = false and p.empresa.id = :empresaId and lower(p.nombre) = lower(:nombre)
              and p.id <> :excluirId
            """)
    boolean existeActivoPorNombreYEmpresaExcluyendo(@Param("nombre") String nombre,
            @Param("empresaId") Long empresaId, @Param("excluirId") Long excluirId);

    /**
     * Detalle del puesto para evaluar: por cada competencia requerida activa,
     * sus factores activos, el puntaje mínimo y la cantidad de preguntas activas de cada
     * factor.
     *
     * @param puestoId id del puesto.
     * @return filas ordenadas por competencia y número de orden del factor.
     */
    @Query("""
            select new com.sorbeterebanado.capital_humano.repository.projection.DisponibilidadFactor(
                c.id, c.nombre, f.id, f.nombre, f.nroOrden, pc.puntajeMinimo, count(pr.id))
            from PuestoCompetencia pc
            join pc.competencia c
            left join c.factores f on f.eliminado = false
            left join f.preguntas pr on pr.eliminado = false
            where pc.puesto.id = :puestoId and c.eliminado = false
            group by c.id, c.nombre, f.id, f.nombre, f.nroOrden, pc.puntajeMinimo
            order by lower(c.nombre), f.nroOrden
            """)
    List<DisponibilidadFactor> buscarDisponibilidadPreguntas(@Param("puestoId") Long puestoId);

    /**
     * Busca puestos activos evaluables (tienen al menos una competencia requerida
     * y cada competencia requerida está activa y tiene al menos un factor activo con
     * {@code minPreguntas} o más preguntas activas).
     *
     * @param minPreguntas mínimo de preguntas activas que debe tener un factor para ser evaluable.
     * @return puestos evaluables con su empresa, ordenados por nombre.
     */
    @Query("""
            select p from Puesto p join fetch p.empresa
            where p.eliminado = false
              and exists (select 1 from PuestoCompetencia pc0 where pc0.puesto = p)
              and not exists (
                  select 1 from PuestoCompetencia pc2 join pc2.competencia c
                  where pc2.puesto = p
                    and (c.eliminado = true
                         or not exists (
                             select 1 from Factor f
                             where f.competencia = c and f.eliminado = false
                               and (select count(pr) from Pregunta pr
                                    where pr.factor = f and pr.eliminado = false) >= :minPreguntas)))
            order by lower(p.nombre), p.id
            """)
    List<Puesto> buscarEvaluables(@Param("minPreguntas") long minPreguntas);

    /**
     * Realiza borrado lógico.
     *
     * @param id id del puesto.
     * @return filas afectadas (1 si se dio de baja, 0 si no existía o ya estaba eliminado).
     */
    @Modifying(flushAutomatically = true)
    @Query("update Puesto p set p.eliminado = true where p.id = :id and p.eliminado = false")
    int marcarEliminado(@Param("id") Long id);
}
