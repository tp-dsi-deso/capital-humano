package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.Respuesta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * Repositorio Spring Data de {@link Respuesta}.
 */
public interface RespuestaRepository extends JpaRepository<Respuesta, Long> {

    /**
     * Respuestas de un cuestionario con opción elegida, pregunta, factor y competencia ya cargados.
     *
     * @param cuestionarioId id del cuestionario.
     * @return respuestas ordenadas por fecha de respuesta.
     */
    @Query("""
            select r from Respuesta r
            join fetch r.opcionElegida
            join fetch r.pregunta p join fetch p.factor f join fetch f.competencia
            where r.cuestionario.id = :cuestionarioId
            order by r.fechaHoraRespuesta, r.id
            """)
    List<Respuesta> buscarDetallePorCuestionario(@Param("cuestionarioId") Long cuestionarioId);

    /**
     * Respuestas ya guardadas de un cuestionario para ciertas preguntas.
     *
     * @param cuestionarioId id del cuestionario.
     * @param preguntaIds    ids de preguntas (no vacío).
     * @return respuestas existentes.
     */
    @Query("select r from Respuesta r where r.cuestionario.id = :cuestionarioId and r.pregunta.id in :preguntaIds")
    List<Respuesta> buscarPorCuestionarioYPreguntas(@Param("cuestionarioId") Long cuestionarioId,
            @Param("preguntaIds") Collection<Long> preguntaIds);
}
