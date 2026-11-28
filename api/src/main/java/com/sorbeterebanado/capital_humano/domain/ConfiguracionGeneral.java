package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ConfiguracionGeneral {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDateTime fechaVigenciaDesde;

    /** {@code null} indica vigencia sin fecha de fin. */
    private LocalDateTime fechaVigenciaHasta;

    @Column(nullable = false, length = 4000)
    private String instruccionesCuestionario;

    @Column(nullable = false)
    private int cantMaxAccesos;

    @Column(nullable = false)
    private int cantPreguntasPorBloque;

    @Column(nullable = false)
    private int tiempoMaxActivoMinutos;

    @Column(nullable = false)
    private int tiempoMaxEnProcesoMinutos;
}
