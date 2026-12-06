package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;

import java.util.ArrayList;
import java.util.List;

/**
 * Característica requerida por un puesto y evaluada mediante factores
 * asociados.
 */
@Entity
@SQLDelete(sql = "UPDATE competencia SET eliminado = true WHERE id = ?")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Competencia {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminado = false;

    @OneToMany(mappedBy = "competencia", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("nroOrden ASC")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Factor> factores = new ArrayList<>();

    /**
     * Indica si la competencia está activa y posee al menos un factor
     * válido para ser evaluada en un puesto.
     */
    public boolean tieneFactoresValidos() {
        if (this.eliminado || this.factores == null) {
            return false;
        }
        return this.factores.stream()
                .anyMatch(f -> f != null && f.esValidoParaEvaluacion());
    }
}
