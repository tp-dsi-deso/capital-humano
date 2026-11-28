package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.SQLDelete;

/**
 * Ítem de evaluación cerrado de opción de selección única asociado a un factor
 * de competencia.
 */

@Entity
@SQLDelete(sql = "UPDATE pregunta SET eliminado = true WHERE id = ?")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Pregunta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 1000)
    private String enunciado;

    @Column(length = 1000)
    private String descripcion;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminado = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "factor_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Factor factor;

    @OneToMany(mappedBy = "pregunta", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("ordenVisualizacion ASC")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Opcion> opciones = new ArrayList<>();

    /**
     * Crea y asocia una nueva opción a la pregunta manteniendo sincronizada la
     * relación bidireccional.
     */
    @ManyToMany(mappedBy = "preguntas", fetch = FetchType.LAZY)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<BloquePreguntas> bloques = new ArrayList<>();

    public void agregarOpcion(Integer ordenVisualizacion, String descripcion, Integer ponderacion) {
        Opcion opcion = Opcion.builder()
                .ordenVisualizacion(ordenVisualizacion)
                .descripcion(descripcion)
                .ponderacion(ponderacion)
                .pregunta(this)
                .build();
        this.opciones.add(opcion);
    }

    /**
     * Vacía la colección de opciones manteniendo la misma instancia de lista
     * para evitar errores de Hibernate con orphanRemoval.
     */
    public void limpiarOpciones() {
        this.opciones.clear();
    }
}
