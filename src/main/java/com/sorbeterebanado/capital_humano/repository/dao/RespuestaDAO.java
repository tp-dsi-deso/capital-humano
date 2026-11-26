package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.Respuesta;
import com.sorbeterebanado.capital_humano.repository.RespuestaRepository;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link Respuesta}.
 */
@Repository
@Transactional(readOnly = true)
public class RespuestaDAO {
    private final RespuestaRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public RespuestaDAO(RespuestaRepository repository) {
        this.repository = repository;
    }

    /**
     * Inserta una respuesta. Si ya existe una para el mismo cuestionario y pregunta,
     * la base lo rechaza y se propaga la excepción.
     *
     * @param respuesta respuesta nueva, con {@code id} en {@code null}.
     * @return {@code true} si se insertó; {@code false} si es {@code null} o ya tiene id.
     */
    @Transactional
    public boolean insertar(Respuesta respuesta) {
        if (respuesta == null || respuesta.getId() != null) {
            return false;
        }
        repository.save(respuesta);
        return true;
    }

    /**
     * Guarda las respuestas de un bloque en una sola transacción.
     * Cada respuesta debe tener cuestionario, pregunta y opción con id, y no puede
     * repetirse la misma pregunta dentro del lote.
     *
     * @param respuestas respuestas a guardar.
     * @return {@code true} si se guardó; {@code false} si el conjunto es {@code null} o vacío.
     * @throws IllegalArgumentException si falta alguna referencia o hay preguntas repetidas.
     */
    @Transactional
    public boolean insertarLote(Set<Respuesta> respuestas) {
        if (respuestas == null || respuestas.isEmpty()) {
            return false;
        }
        Map<Long, List<Respuesta>> porCuestionario = new LinkedHashMap<>();
        var vistas = new HashSet<String>();
        for (Respuesta r : respuestas) {
            if (r.getCuestionario() == null || r.getCuestionario().getId() == null
                    || r.getPregunta() == null || r.getPregunta().getId() == null
                    || r.getOpcionElegida() == null || r.getOpcionElegida().getId() == null) {
                throw new IllegalArgumentException("Cada respuesta requiere cuestionario, pregunta y opción con id");
            }
            if (!vistas.add(r.getCuestionario().getId() + ":" + r.getPregunta().getId())) {
                throw new IllegalArgumentException("Pregunta repetida en el lote de respuestas");
            }
            porCuestionario.computeIfAbsent(r.getCuestionario().getId(), k -> new ArrayList<>()).add(r);
        }
        var nuevas = new ArrayList<Respuesta>();
        porCuestionario.forEach((cuestionarioId, lote) -> {
            var preguntaIds = lote.stream().map(r -> r.getPregunta().getId()).toList();
            Map<Long, Respuesta> existentes = repository.buscarPorCuestionarioYPreguntas(cuestionarioId, preguntaIds)
                    .stream().collect(Collectors.toMap(r -> r.getPregunta().getId(), r -> r));
            for (Respuesta r : lote) {
                var existente = existentes.get(r.getPregunta().getId());
                if (existente == null) {
                    nuevas.add(r);
                } else {
                    existente.setOpcionElegida(r.getOpcionElegida());
                    existente.setFechaHoraRespuesta(r.getFechaHoraRespuesta());
                }
            }
        });
        repository.saveAll(nuevas);
        repository.flush();
        return true;
    }

    /**
     * Busca respuestas de un cuestionario con opción elegida, pregunta, factor y competencia cargados.
     *
     * @param cuestionarioId id del cuestionario.
     * @return respuestas ordenadas por fecha de respuesta.
     */
    public Set<Respuesta> buscarPorCuestionario(long cuestionarioId) {
        return new java.util.LinkedHashSet<>(repository.buscarDetallePorCuestionario(cuestionarioId));
    }
}
