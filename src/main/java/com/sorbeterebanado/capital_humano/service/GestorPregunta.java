
package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.dao.PreguntaDAO;
import com.sorbeterebanado.capital_humano.dao.FactorDAO;
import com.sorbeterebanado.capital_humano.dao.AuditoriaDAO;

import org.springframework.stereotype.Service;

@Service
public class GestorPregunta {

    private final PreguntaDAO preguntaDAO;
    private final FactorDAO factorDAO;
    private final AuditoriaDAO auditoriaDAO;

    public GestorPregunta(
            PreguntaDAO preguntaDAO,
            FactorDAO factorDAO,
            AuditoriaDAO auditoriaDAO) {

        this.preguntaDAO = preguntaDAO;
        this.factorDAO = factorDAO;
        this.auditoriaDAO = auditoriaDAO;
    }

}
