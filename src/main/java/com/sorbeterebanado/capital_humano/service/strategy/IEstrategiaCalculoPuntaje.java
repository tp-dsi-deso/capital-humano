package com.sorbeterebanado.capital_humano.service.strategy;

import com.sorbeterebanado.capital_humano.domain.PuestoCompetencia;
import com.sorbeterebanado.capital_humano.domain.Respuesta;
import com.sorbeterebanado.capital_humano.domain.ResultadoCompetencia;
import com.sorbeterebanado.capital_humano.domain.ResultadoFactor;

import java.math.BigDecimal;
import java.util.List;

/** Patrón Strategy: algoritmo de cálculo de puntajes de un cuestionario. */
public interface IEstrategiaCalculoPuntaje {

    /** Puntaje de un factor a partir de las respuestas a sus preguntas. */
    BigDecimal calcularPuntajeFactor(List<Respuesta> respuestas);

    /** Puntaje de una competencia a partir de los resultados de sus factores evaluados. */
    BigDecimal calcularPuntajeCompetencia(List<ResultadoFactor> resultadosFactor);

    /** Puntaje global del cuestionario a partir de los resultados por competencia y los requisitos del puesto. */
    BigDecimal calcularPuntajeCuestionario(List<ResultadoCompetencia> resultadosCompetencia,
            List<PuestoCompetencia> requisitosPuesto);
}
