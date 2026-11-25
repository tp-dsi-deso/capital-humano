package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.*;
import org.hibernate.annotations.Check;

/**
 * Asociación que especifica el puntaje mínimo exigido en una competencia para
 * un puesto determinado.
 */

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PuestoCompetencia {
    @EmbeddedId
    private PuestoCompetenciaId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("puestoId")
    @JoinColumn(name = "puesto_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Puesto puesto;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("competenciaId")
    @JoinColumn(name = "competencia_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Competencia competencia;

    @Min(0)
    @Max(10)
    @Column(nullable = false)
    private Integer puntajeMinimo;
}
