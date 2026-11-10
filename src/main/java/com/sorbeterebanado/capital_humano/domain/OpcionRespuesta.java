package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "opcion_respuesta")
@SQLDelete(sql = "UPDATE opcion_respuesta SET eliminada = true WHERE id = ?")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OpcionRespuesta {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(length = 1000)
    private String descripcion;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminada = false;

    // Sin REMOVE ni orphanRemoval, porque la baja lógica del grupo no debe borrar físicamente
    // opciones que ya pudieron ser elegidas en cuestionarios anteriores.
    @OneToMany(mappedBy = "opcionRespuesta", cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @OrderBy("ordenVisualizacion ASC")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Opcion> opciones = new ArrayList<>();
}
