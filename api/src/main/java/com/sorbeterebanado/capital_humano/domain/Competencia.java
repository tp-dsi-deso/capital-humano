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

    /**
     * Crea un factor y lo incorpora a la competencia, estableciendo
     * ambos extremos de la relación.
     *
     * @param nombre nombre del factor.
     * @param descripcion descripción del factor.
     * @param nroOrden número de orden del factor dentro de la competencia.
     * @return factor creado y asociado a la competencia.
     */
    public Factor agregarFactor(
            String nombre,
            String descripcion,
            Integer nroOrden) {

        Factor factor = Factor.builder()
                .nombre(nombre)
                .descripcion(descripcion)
                .nroOrden(nroOrden)
                .competencia(this)
                .build();

        this.factores.add(factor);

        return factor;
    }
}
