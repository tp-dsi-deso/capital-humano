package com.sorbeterebanado.capital_humano.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Provee el reloj del sistema para los servicios que validan plazos y vigencia
 * temporal.
 */
@Configuration
public class ClockConfig {

    private static final ZoneId ZONA_ARGENTINA = ZoneId.of("America/Argentina/Buenos_Aires");

    @Bean
    public Clock clock() {
        return Clock.system(ZONA_ARGENTINA);
    }
}