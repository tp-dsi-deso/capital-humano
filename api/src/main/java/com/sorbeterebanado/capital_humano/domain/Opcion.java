package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

/**
 * Alternativa de respuesta perteneciente exclusivamente a una pregunta.
 * Contiene una ponderación numérica y un orden determinista de visualización.
 */

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Opcion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Integer ordenVisualizacion;

    @Column(nullable = false, length = 300)
    private String descripcion;

    @Column(nullable = false)
    private Integer ponderacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pregunta_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Pregunta pregunta;

}
