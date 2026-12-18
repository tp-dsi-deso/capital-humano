package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.BloquePreguntas;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.Pregunta;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositorio Spring Data de {@link Cuestionario}.
 */
public interface CuestionarioRepository extends JpaRepository<Cuestionario, Long> {
        /**
         * Indica si ya existe un cuestionario con esa clave de ingreso.
         *
         * @param claveIngreso clave a verificar.
         * @return {@code true} si existe.
         */
        boolean existsByClaveIngreso(String claveIngreso);

        /**
         * Busca cuestionarios con candidato y puesto, del más reciente al más antiguo.
         *
         * @return todos los cuestionarios.
         */
        @Query("""
                        select c from Cuestionario c join fetch c.candidato join fetch c.evaluacion e join fetch e.puesto
                        order by c.fechaCreacion desc, c.id desc
                        """)
        List<Cuestionario> buscarTodosOrdenados();

        /**
         * Busca un cuestionario con candidato, puesto, bloques (ordenados) y las
         * preguntas de cada bloque.
         *
         * @param id id del cuestionario.
         * @return el cuestionario con ese detalle, o vacío.
         */
        @Query("""
                        select c from Cuestionario c
                        join fetch c.candidato join fetch c.evaluacion e join fetch e.puesto p join fetch p.empresa join fetch c.configuracion
                        left join fetch c.bloques b
                        where c.id = :id
                        """)
        Optional<Cuestionario> buscarConBloques(@Param("id") Long id);

        /**
         * Inicializa las preguntas (en su orden) de los bloques de un cuestionario
         * en una consulta separada para evitar duplicación de elementos en el bag
         * {@code bloques}.
         *
         * @param cuestionarioId id del cuestionario.
         * @return bloques del cuestionario con sus preguntas inicializadas.
         */
        @Query("select b from BloquePreguntas b left join fetch b.preguntas where b.cuestionario.id = :cuestionarioId order by b.numeroBloque asc")
        List<BloquePreguntas> cargarBloquesConPreguntas(@Param("cuestionarioId") Long cuestionarioId);
        /**
         * Inicializa las opciones (ordenadas) de las preguntas indicadas. Sirve para
         * completar en la sesión actual las preguntas ya cargadas; el resultado se
         * ignora.
         *
         * @param preguntaIds ids de preguntas (no vacío).
         * @return preguntas con opciones inicializadas.
         */
        @Query("select p from Pregunta p left join fetch p.opciones where p.id in :preguntaIds")
        List<Pregunta> cargarPreguntasConOpciones(@Param("preguntaIds") Collection<Long> preguntaIds);
        /**
         * Busca cuestionarios de las evaluaciones indicadas con candidato, evaluación y
         * resultados por competencia.
         *
         * @param ids ids de evaluaciones (no vacío).
         * @return cuestionarios ordenados por id.
         */
        @Query("""
                        select c from Cuestionario c
                        join fetch c.candidato join fetch c.evaluacion
                        left join fetch c.resultadosCompetencia rc left join fetch rc.competencia
                        where c.evaluacion.id in :ids
                        order by c.id
                        """)
        List<Cuestionario> buscarConResultadosPorEvaluaciones(@Param("ids") Collection<Long> ids);

        /**
         * Busca cuestionarios de las evaluaciones y candidatos indicados.
         *
         * @param candidatoNro nro de candidato.
         * @param evaluacionIds ids de evaluaciones.
         * @return cuestionarios de las evaluaciones y candidatos.
         */
        @Query("""
            select c from Cuestionario c
            join fetch c.candidato
            join fetch c.evaluacion e
            join fetch e.puesto
            left join fetch c.resultadosCompetencia rc
            left join fetch rc.competencia
            where c.candidato.nro = :candidatoNro and c.evaluacion.id in :evaluacionIds
            order by e.id
            """)
        List<Cuestionario> buscarPorCandidatoYEvaluaciones(
                @Param("candidatoNro") Long candidatoNro,
                @Param("evaluacionIds") Collection<Long> evaluacionIds);

       /**
        * Inicializa las respuestas (con opción elegida y pregunta) de los cuestionarios
        * de las evaluaciones indicadas; el resultado se ignora.
        *
        * @param ids ids de evaluaciones (no vacío).
        * @return cuestionarios con respuestas inicializadas.
        */
        @Query("""
            select c from Cuestionario c
            left join fetch c.respuestas r left join fetch r.opcionElegida left join fetch r.pregunta
            where c.evaluacion.id in :ids
            """)
        List<Cuestionario> cargarRespuestasPorEvaluaciones(@Param("ids") Collection<Long> ids);

        /**
         * Login del candidato: cuestionario con esa clave de un candidato activo con
         * ese documento.
         *
         * @param tipoDoc tipo de documento.
         * @param nroDoc  número de documento.
         * @param clave   clave de ingreso (comparación exacta).
         * @param estados estados válidos para ingresar.
         * @return el cuestionario con candidato y puesto cargados, o vacío.
         */
        @Query("""
                        select c from Cuestionario c join fetch c.candidato ca join fetch c.evaluacion e join fetch e.puesto
                        where c.claveIngreso = :clave and c.estado in :estados
                          and ca.eliminado = false and lower(ca.tipoDoc) = lower(:tipoDoc) and ca.nroDoc = :nroDoc
                        """)
        Optional<Cuestionario> buscarPorCredenciales(@Param("tipoDoc") String tipoDoc, @Param("nroDoc") String nroDoc,
                        @Param("clave") String clave, @Param("estados") Collection<EstadoCuestionario> estados);

        /**
         * Login del candidato sin restringir el estado del cuestionario: permite que
         * cuestionarios cerrados o vencidos accedan al cuestionario a través del login para 
         * informar el motivo.
         *
         * @param tipoDoc tipo de documento.
         * @param nroDoc  número de documento.
         * @param clave   clave de ingreso (comparación exacta).
         * @return el cuestionario con candidato y puesto cargados, o vacío.
         */
        @Query("""
                        select c from Cuestionario c 
                        join fetch c.candidato ca 
                        join fetch c.evaluacion e 
                        join fetch e.puesto
                        where c.claveIngreso = :clave
                          and ca.eliminado = false 
                          and lower(ca.tipoDoc) = lower(:tipoDoc) 
                          and ca.nroDoc = :nroDoc
                        """)
        Optional<Cuestionario> buscarPorCredencialesEnCualquierEstado(
                        @Param("tipoDoc") String tipoDoc,
                        @Param("nroDoc") String nroDoc,
                        @Param("clave") String clave);

        /**
         * Busca Ids de los bloques sin completar de un cuestionario, del menor
         * {@code numeroBloque} al mayor.
         *
         * @param cuestionarioId id del cuestionario.
         * @param limit          cantidad máxima (1 para el bloque actual).
         * @return ids de bloques pendientes.
         */
        @Query("""
                        select b.id from BloquePreguntas b
                        where b.cuestionario.id = :cuestionarioId and b.completado = false
                        order by b.numeroBloque asc
                        """)
        List<Long> buscarIdsBloquesPendientes(@Param("cuestionarioId") Long cuestionarioId, Limit limit);

        /**
         * Carga un bloque con sus preguntas (en su orden).
         *
         * @param bloqueId id del bloque.
         * @return el bloque con preguntas, o vacío.
         */
        @Query("select b from BloquePreguntas b left join fetch b.preguntas where b.id = :bloqueId")
        Optional<BloquePreguntas> cargarBloqueConPreguntas(@Param("bloqueId") Long bloqueId);

        /**
         * Busca cuestionarios abiertos que superaron el tiempo máximo.
         *
         * @param activo          estado ACTIVO.
         * @param enProceso       estado EN_PROCESO.
         * @param limiteActivo    instante límite para los ACTIVO.
         * @param limiteEnProceso instante límite para los EN_PROCESO.
         * @return cuestionarios vencidos con su candidato, ordenados por id.
         */
        @Query("""
                        select c from Cuestionario c join fetch c.candidato
                        where (c.estado = :activo and c.fechaCreacion < :limiteActivo)
                           or (c.estado = :enProceso and c.fechaPrimerIngreso < :limiteEnProceso)
                        order by c.id
                        """)
        List<Cuestionario> buscarVencidos(@Param("activo") EstadoCuestionario activo,
                        @Param("enProceso") EstadoCuestionario enProceso,
                        @Param("limiteActivo") LocalDateTime limiteActivo,
                        @Param("limiteEnProceso") LocalDateTime limiteEnProceso);

        /**
         * Toma un bloqueo de escritura ({@code SELECT ... FOR UPDATE}) sobre la fila
         * del
         * cuestionario.
         *
         * @param id id del cuestionario.
         * @return el cuestionario bloqueado, o vacío si no existe.
         */
        @Lock(LockModeType.PESSIMISTIC_WRITE)
        @Query("select c from Cuestionario c where c.id = :id")
        Optional<Cuestionario> bloquearPorId(@Param("id") Long id);
}
