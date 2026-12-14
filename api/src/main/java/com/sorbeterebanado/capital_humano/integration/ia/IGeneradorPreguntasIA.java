package com.sorbeterebanado.capital_humano.integration.ia;

import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.dto.PreguntaAltaDTO;

/**
 * Contrato para la generación de propuestas de preguntas
 * mediante servicios de inteligencia artificial.
 */
public interface IGeneradorPreguntasIA {

    /**
     * Genera una propuesta de pregunta para el factor seleccionado.
     *
     * @param competencia competencia que se desea evaluar.
     * @param factor factor que se desea evaluar.
     * @return datos de la pregunta generada, sin persistir.
     */
    PreguntaAltaDTO generarPregunta(
            Competencia competencia,
            Factor factor);
}