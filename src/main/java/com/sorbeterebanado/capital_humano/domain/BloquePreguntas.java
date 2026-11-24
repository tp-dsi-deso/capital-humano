package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BloquePreguntas {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private int numeroBloque;

    @Column(nullable = false)
    @Builder.Default
    private boolean completado = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuestionario_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Cuestionario cuestionario;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(name = "bloque_pregunta", joinColumns = @JoinColumn(name = "bloque_id"), inverseJoinColumns = @JoinColumn(name = "pregunta_id"))
    @OrderColumn(name = "orden")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Pregunta> preguntas = new ArrayList<>();
}