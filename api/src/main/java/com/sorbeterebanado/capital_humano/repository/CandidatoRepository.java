package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data de {@link Candidato}. Las búsquedas con filtros
 * opcionales usan {@link JpaSpecificationExecutor} (ver {@code CandidatoSpecs}).
 */
public interface CandidatoRepository extends JpaRepository<Candidato, Long>, JpaSpecificationExecutor<Candidato> {
        /**
         * Busca un candidato activo por nro.
         *
         * @param nro nro del candidato.
         * @return el candidato, o vacío si no existe o está eliminado.
         */
        Optional<Candidato> findByNroAndEliminadoFalse(Long nro);

        /**
         * Indica si existe un candidato activo con ese nro.
         *
         * @param nro nro del candidato.
         * @return {@code true} si existe y no está eliminado.
         */
        boolean existsByNroAndEliminadoFalse(Long nro);

        /**
         * Lista los candidatos activos ordenados por apellido y nombre.
         *
         * @return candidatos activos.
         */
        @Query("select c from Candidato c where c.eliminado = false order by lower(c.apellido), lower(c.nombre), c.nro")
        List<Candidato> buscarActivosOrdenados();

        /**
         * Busca por documento, incluyendo candidatos eliminados.
         *
         * @param tipoDoc tipo de documento.
         * @param nroDoc  número de documento.
         * @return el candidato (activo o no), o vacío.
         */
        @Query("select c from Candidato c where c.tipoDoc = :tipoDoc and c.nroDoc = :nroDoc")
        Optional<Candidato> buscarPorDocumento(@Param("tipoDoc") String tipoDoc, @Param("nroDoc") String nroDoc);

        /**
         * Login del candidato: candidato activo con ese documento (tipo sin distinguir
         * mayúsculas) que tenga un cuestionario con esa clave de ingreso y en alguno
         * de los estados dados.
         *
         * @param tipoDoc tipo de documento.
         * @param nroDoc  número de documento.
         * @param clave   clave de ingreso del cuestionario (comparación exacta).
         * @param estados estados válidos para ingresar.
         * @return el candidato, o vacío si las credenciales no coinciden.
         */
        @Query("""
                        select ca from Candidato ca
                        where ca.eliminado = false
                          and lower(ca.tipoDoc) = lower(:tipoDoc) and ca.nroDoc = :nroDoc
                          and exists (select 1 from Cuestionario q
                                      where q.candidato = ca and q.claveIngreso = :clave and q.estado in :estados)
                        """)
        Optional<Candidato> buscarPorCredenciales(@Param("tipoDoc") String tipoDoc, @Param("nroDoc") String nroDoc,
                        @Param("clave") String clave, @Param("estados") Collection<EstadoCuestionario> estados);

        /**
         * Indica si el candidato tiene algún cuestionario en alguno de los estados
         * dados.
         *
         * @param candidatoNro nro del candidato.
         * @param estados     estados a considerar.
         * @return {@code true} si tiene al menos un cuestionario en esos estados.
         */
        @Query("select count(q) > 0 from Cuestionario q where q.candidato.nro = :candidatoNro and q.estado in :estados")
        boolean tieneCuestionarioEnEstados(@Param("candidatoNro") Long candidatoNro,
                        @Param("estados") Collection<EstadoCuestionario> estados);

        /**
         * Devuelve los nros de los candidatos indicados que tienen al menos un
         * cuestionario en alguno de los estados dados.
         *
         * @param candidatoNros nros de candidatos a consultar (no vacío).
         * @param estados      estados de cuestionario a considerar (no vacío).
         * @return nros de candidatos que cumplen la condición, sin repetir.
         */
        @Query("""
                        select distinct q.candidato.nro from Cuestionario q
                        where q.candidato.nro in :candidatoNros and q.estado in :estados
                        """)
        List<Long> buscarNrosConCuestionarioEnEstados(@Param("candidatoNros") Collection<Long> candidatoNros,
                        @Param("estados") Collection<EstadoCuestionario> estados);

        /**
         * Realiza borrado lógico.
         *
         * @param nro nro del candidato.
         * @return filas afectadas (1 si se dio de baja, 0 si no existía o ya estaba
         *         eliminado).
         */
        @Modifying(flushAutomatically = true)
        @Query("update Candidato c set c.eliminado = true where c.nro = :nro and c.eliminado = false")
        int marcarEliminado(@Param("nro") Long nro);

        /**
         * Reactiva un candidato dado de baja ({@code eliminado = false}).
         *
         * @param nro nro del candidato.
         * @return filas afectadas (1 si se reactivó, 0 si no existía o ya estaba
         *         activo).
         */
        @Modifying(flushAutomatically = true)
        @Query("update Candidato c set c.eliminado = false where c.nro = :nro and c.eliminado = true")
        int reactivar(@Param("nro") Long nro);
}
