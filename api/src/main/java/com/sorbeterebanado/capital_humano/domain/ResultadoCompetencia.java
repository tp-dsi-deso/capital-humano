package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

//Puntaje obtenido por un cuestionario en una competencia, calculado al finalizar el cuestionario como el promedio de los puntajes de sus factores
@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_resultado_competencia_cuestionario", columnNames = {
        "cuestionario_id", "competencia_id" }))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResultadoCompetencia {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "resultado_competencia_seq")
    @SequenceGenerator(name = "resultado_competencia_seq", sequenceName = "resultado_competencia_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, precision = 8, scale = 2)
    private BigDecimal puntaje;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuestionario_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Cuestionario cuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competencia_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Competencia competencia;

    @OneToMany(mappedBy = "resultadoCompetencia", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<ResultadoFactor> resultadosFactor = new ArrayList<>();


    public void agregarResultadoFactor(ResultadoFactor resultadoFactor) {
        resultadoFactor.setResultadoCompetencia(this);
        this.resultadosFactor.add(resultadoFactor);
    }
}
