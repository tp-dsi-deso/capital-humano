package com.sorbeterebanado.capital_humano.repository.dao;

import com.sorbeterebanado.capital_humano.domain.ConfiguracionGeneral;
import com.sorbeterebanado.capital_humano.repository.ConfiguracionRepository;
import org.springframework.data.domain.Limit;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * DAO de {@link ConfiguracionGeneral}: parámetros de funcionamiento de los
 * cuestionarios, con período de vigencia.
 */
@Repository
@Transactional(readOnly = true)
public class ConfiguracionDAO {
    private final ConfiguracionRepository repository;

    /**
     * Crea el DAO con sus dependencias.
     *
     * @param repository repositorio Spring Data.
     */
    public ConfiguracionDAO(ConfiguracionRepository repository) {
        this.repository = repository;
    }

    /**
     * Configuración vigente ahora: {@code fechaVigenciaDesde <= ahora} y
     * ({@code fechaVigenciaHasta} nula o {@code >= ahora}); si hay varias, la de
     * {@code fechaVigenciaDesde} más reciente.
     *
     * @return la configuración vigente, o {@code null} si no hay ninguna.
     */
    public ConfiguracionGeneral buscarConfiguracionVigente() {
        return buscarConfiguracionVigente(LocalDateTime.now());
    }

    /**
     * Configuración vigente en un instante dado.
     *
     * @param ahora instante de evaluación.
     * @return la configuración vigente en ese instante, o {@code null} si no hay ninguna.
     */
    public ConfiguracionGeneral buscarConfiguracionVigente(LocalDateTime ahora) {
        List<ConfiguracionGeneral> vigentes = repository.buscarVigentes(ahora, Limit.of(1));
        return vigentes.isEmpty() ? null : vigentes.get(0);
    }
}
