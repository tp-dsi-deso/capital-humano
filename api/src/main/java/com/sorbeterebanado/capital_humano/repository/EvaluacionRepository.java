package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.Evaluacion;
import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.repository.projection.PuestoConEvaluaciones;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data de {@link Evaluacion}.
 */
public interface EvaluacionRepository extends JpaRepository<Evaluacion, Long> {

    /**
     * Busca una evaluación con puesto (y su empresa), consultor y cuestionarios con su candidato.
     *
     * @param id id de la evaluación.
     * @return la evaluación con ese detalle, o vacío.
     */
    @Query("""
            select e from Evaluacion e
            join fetch e.puesto p join fetch p.empresa join fetch e.consultor
            left join fetch e.cuestionarios c left join fetch c.candidato
            where e.id = :id
            """)
    Optional<Evaluacion> buscarConCuestionarios(@Param("id") Long id);

    /**
     * Busca todas las evaluaciones, listándolas con puesto, empresa y
     * consultor (sin cuestionarios), de la más reciente a la más antigua.
     *
     * @return evaluaciones.
     */
    @Query("""
            select e from Evaluacion e
            join fetch e.puesto p join fetch p.empresa join fetch e.consultor
            order by e.fechaCreacion desc, e.id desc
            """)
    List<Evaluacion> buscarTodasOrdenadas();

    /**
     * Busca evaluaciones de un puesto, listándolas con consultor y
     * cuestionarios (con su candidato), de la más reciente a la más antigua.
     *
     * @param puestoId id del puesto.
     * @return evaluaciones del puesto.
     */
    @Query("""
            select e from Evaluacion e
            join fetch e.puesto p join fetch p.empresa join fetch e.consultor
            left join fetch e.cuestionarios c left join fetch c.candidato
            where p.id = :puestoId
            order by e.fechaCreacion desc, e.id desc
            """)
    List<Evaluacion> buscarPorPuestoConCuestionarios(@Param("puestoId") Long puestoId);

    /**
     * Busca evaluaciones por ids, listándolas con puesto, consultor y cuestionarios (con su candidato).
     *
     * @param ids ids de evaluaciones (no vacío).
     * @return evaluaciones ordenadas por id.
     */
    @Query("""
            select e from Evaluacion e
            join fetch e.puesto p join fetch p.empresa join fetch e.consultor
            left join fetch e.cuestionarios c left join fetch c.candidato
            where e.id in :ids
            order by e.id
            """)
    List<Evaluacion> buscarPorIdsConCuestionarios(@Param("ids") Collection<Long> ids);

    /**
     * Carga los requisitos (competencia y puntaje mínimo) de los puestos de las
     * evaluaciones indicadas. Sirve ejecutarlo para inicializar, en la misma sesión, la
     * colección de requisitos de los puestos ya cargados; el resultado se ignora.
     *
     * @param ids ids de evaluaciones (no vacío).
     * @return puestos con requisitos inicializados.
     */
    @Query("""
            select p from Puesto p
            left join fetch p.competencias pc left join fetch pc.competencia
            where p.id in (select e.puesto.id from Evaluacion e where e.id in :ids)
            """)
    List<Puesto> cargarRequisitosDePuestos(@Param("ids") Collection<Long> ids);

    /**
     * Puestos activos con al menos una evaluación, con conteos.
     * Los puestos eliminados no se incluyen.
     *
     * @param completo estado que se cuenta como cuestionario completo (COMPLETO).
     * @return un resumen por puesto, ordenado por nombre de puesto.
     */
    @Query("""
            select new com.sorbeterebanado.capital_humano.repository.projection.PuestoConEvaluaciones(
                p.id, p.nombre, emp.id, emp.nombre,
                count(distinct e.id), count(distinct c.candidato.nro), count(c.id),
                count(case when c.estado = :completo then c.id end))
            from Evaluacion e
            join e.puesto p join p.empresa emp join e.cuestionarios c
            where p.eliminado = false
            group by p.id, p.nombre, emp.id, emp.nombre
            order by lower(p.nombre), emp.id
            """)
    List<PuestoConEvaluaciones> resumirPuestosConEvaluaciones(@Param("completo") EstadoCuestionario completo);

     /**
     * Obtiene el identificador de la evaluación más reciente creada por un consultor.
     *
     * @param usuarioIdLdap usuario LDAP del consultor en mayúsculas.
     * @param limit         cantidad máxima de resultados.
     * @return lista con el id más reciente, o vacía si el consultor no creó evaluaciones.
     */
    @Query("""
            select e.id from Evaluacion e
            where upper(e.consultor.usuarioIdLdap) = :usuarioIdLdap
            order by e.fechaCreacion desc, e.id desc
            """)
    List<Long> buscarUltimoIdPorConsultor(@Param("usuarioIdLdap") String usuarioIdLdap, Limit limit);

    /**
     * Busca una evaluación con puesto, empresa, consultor y cuestionarios con su
     * candidato y configuración vigente al momento de la creación.
     *
     * @param id id de la evaluación.
     * @return la evaluación con ese detalle, o vacío.
     */
    @Query("""
            select distinct e from Evaluacion e
            join fetch e.puesto p join fetch p.empresa join fetch e.consultor
            left join fetch e.cuestionarios c left join fetch c.candidato left join fetch c.configuracion
            where e.id = :id
            """)
    Optional<Evaluacion> buscarConCuestionariosYConfiguracion(@Param("id") Long id);
}
