package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.*;
import com.sorbeterebanado.capital_humano.dto.ResultadoCompetenciaDTO;
import com.sorbeterebanado.capital_humano.exception.EstadoCuestionarioInvalidoException;
import com.sorbeterebanado.capital_humano.repository.dao.PuestoCompetenciaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.RespuestaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.ResultadoCompetenciaDAO;
import com.sorbeterebanado.capital_humano.service.strategy.IEstrategiaCalculoPuntaje;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Orquesta el cálculo de resultados al completarse un cuestionario. Delega los algoritmos en la
 * {@link IEstrategiaCalculoPuntaje} y persiste respetando las FK: primero el
 * {@link ResultadoCompetencia} (padre) y luego sus {@link ResultadoFactor} (hijos).
 */
@Component
@RequiredArgsConstructor
public class CalculadorPuntajeCuestionario {

    private final IEstrategiaCalculoPuntaje estrategia;
    private final RespuestaDAO respuestaDAO;
    private final ResultadoCompetenciaDAO resultadoCompetenciaDAO;
    private final PuestoCompetenciaDAO puestoCompetenciaDAO;

    /**
     * Calcula y persiste resultados por factor y competencia, y fija {@code cuestionario.puntajeObtenido}.
     *
     * @param cuestionario cuestionario ya finalizado, con todas sus respuestas persistidas.
     * @return puntaje por competencia, ordenado por nombre (uso interno, no para el candidato).
     */
    public List<ResultadoCompetenciaDTO> calcularResultados(Cuestionario cuestionario) {
        if (!cuestionario.getResultadosCompetencia().isEmpty()) {
            throw new EstadoCuestionarioInvalidoException(
                    "Los resultados del cuestionario " + cuestionario.getId() + " ya fueron calculados");
        }

        List<Respuesta> respuestas = List.copyOf(respuestaDAO.buscarPorCuestionario(cuestionario.getId()));
        Map<Long, List<Respuesta>> porCompetencia = respuestas.stream().collect(Collectors.groupingBy(
                r -> r.getPregunta().getFactor().getCompetencia().getId(), LinkedHashMap::new, Collectors.toList()));

        List<ResultadoCompetencia> resultados = new ArrayList<ResultadoCompetencia>();
        for (var respuestasCompetencia : porCompetencia.values()) {
            Competencia competencia = respuestasCompetencia.get(0).getPregunta().getFactor().getCompetencia();
            ResultadoCompetencia resComp = new ResultadoCompetencia();
            resComp.setCompetencia(competencia);

            for (var respuestasFactor : agruparPorFactorOrdenado(respuestasCompetencia)) {
                ResultadoFactor resFact = new ResultadoFactor();
                resFact.setFactor(respuestasFactor.get(0).getPregunta().getFactor());
                resFact.setPuntaje(estrategia.calcularPuntajeFactor(respuestasFactor));
                resFact.setResultadoCompetencia(resComp);
                resComp.getResultadosFactor().add(resFact);
            }
            resComp.setPuntaje(estrategia.calcularPuntajeCompetencia(resComp.getResultadosFactor()));

            cuestionario.agregarResultadoCompetencia(resComp);
            resultados.add(resComp);
        }
        if (!resultados.isEmpty() && !resultadoCompetenciaDAO.insertarLote(new LinkedHashSet<>(resultados))) {
            throw new IllegalStateException(
                    "No se pudieron persistir los resultados del cuestionario " + cuestionario.getId());
        }

        List<PuestoCompetencia> requisitos = List.copyOf(puestoCompetenciaDAO.buscarPorPuesto(cuestionario.puestoEvaluado().getId()));
        cuestionario.setPuntajeObtenido(estrategia.calcularPuntajeCuestionario(resultados, requisitos));

        return resultados.stream()
                .map(rc -> new ResultadoCompetenciaDTO(rc.getCompetencia().getNombre(), rc.getPuntaje()))
                .sorted(Comparator.comparing(ResultadoCompetenciaDTO::competenciaNombre, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    private static List<List<Respuesta>> agruparPorFactorOrdenado(List<Respuesta> respuestasCompetencia) {
        return respuestasCompetencia.stream()
                .collect(Collectors.groupingBy(r -> r.getPregunta().getFactor().getId(), LinkedHashMap::new,
                        Collectors.toList()))
                .values().stream()
                .sorted(Comparator.comparingInt(l -> l.get(0).getPregunta().getFactor().getNroOrden()))
                .toList();
    }
}
