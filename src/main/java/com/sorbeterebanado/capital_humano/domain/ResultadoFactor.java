package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

/**
 * Puntaje calculado de un factor dentro de un {@link ResultadoCompetencia}.
 */

@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_resultado_factor_competencia", columnNames = {"resultado_competencia_id", "factor_id" }))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResultadoFactor {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "resultado_factor_seq")
    @SequenceGenerator(name = "resultado_factor_seq", sequenceName = "resultado_factor_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal puntaje;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resultado_competencia_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private ResultadoCompetencia resultadoCompetencia;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "factor_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Factor factor;
}
