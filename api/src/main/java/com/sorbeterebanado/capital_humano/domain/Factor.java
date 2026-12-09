package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;

import java.util.ArrayList;
import java.util.List;

/**
 * Subdivisión medible de una competencia que agrupa preguntas.
 * Para ser evaluable en un puesto debe poseer al menos 2 preguntas activas.
 */
@Entity
@SQLDelete(sql = "UPDATE factor SET eliminado = true WHERE id = ?")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Factor {
    public static final int MINIMO_PREGUNTAS_EVALUACION = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(nullable = false)
    private Integer nroOrden;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminado = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "competencia_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Competencia competencia;

    // Sin REMOVE ni orphanRemoval, porque dar de baja un factor no debe borrar
    // físicamente sus preguntas.
    @OneToMany(mappedBy = "factor", cascade = { CascadeType.PERSIST, CascadeType.MERGE })
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Pregunta> preguntas = new ArrayList<>();

    /**
     * Cuenta las preguntas activas (no eliminadas lógicamente) asociadas al factor.
     */
    public int contarPreguntasActivas() {
        if (this.preguntas == null) {
            return 0;
        }
        return (int) this.preguntas.stream()
                .filter(p -> p != null && !p.isEliminado())
                .count();
    }

    /**
     * Indica si el factor está activo y posee al menos el mínimo de preguntas
     * activas requerido para participar en una evaluación.
     */
    public boolean esValidoParaEvaluacion() {
        return !this.eliminado && contarPreguntasActivas() >= MINIMO_PREGUNTAS_EVALUACION;
    }
}
