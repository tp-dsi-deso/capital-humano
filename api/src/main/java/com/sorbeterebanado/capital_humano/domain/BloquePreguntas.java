package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Agrupación secuencial de preguntas presentadas en un paso del cuestionario.
 * Garantiza el orden determinista del examen y evita retroceder sobre bloques
 * completados.
 */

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
    
    public void agregarPregunta(Pregunta pregunta) {
    
        if (pregunta == null) {
            return;
        }
    
        if (!this.preguntas.contains(pregunta)) {
            this.preguntas.add(pregunta);
        }
    
        if (pregunta.getBloques() == null) {
            pregunta.setBloques(new ArrayList<>());
        }
    
        if (!pregunta.getBloques().contains(this)) {
            pregunta.getBloques().add(this);
        }
    }

}
