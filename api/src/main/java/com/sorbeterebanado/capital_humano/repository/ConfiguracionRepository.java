package com.sorbeterebanado.capital_humano.repository;

import com.sorbeterebanado.capital_humano.domain.ConfiguracionGeneral;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Repositorio Spring Data de {@link ConfiguracionGeneral}.
 */
public interface ConfiguracionRepository extends JpaRepository<ConfiguracionGeneral, Long> {
    /**
     * Busca configuraciones vigentes, de la más reciente a la más antigua.
     *
     * @param ahora instante de evaluación.
     * @param limit cantidad máxima de filas.
     * @return configuraciones vigentes ordenadas por {@code fechaVigenciaDesde} descendente.
     */
    @Query("""
            select c from ConfiguracionGeneral c
            where c.fechaVigenciaDesde <= :ahora
              and (c.fechaVigenciaHasta is null or c.fechaVigenciaHasta >= :ahora)
            order by c.fechaVigenciaDesde desc, c.id desc
            """)
    List<ConfiguracionGeneral> buscarVigentes(@Param("ahora") LocalDateTime ahora, Limit limit);
}
