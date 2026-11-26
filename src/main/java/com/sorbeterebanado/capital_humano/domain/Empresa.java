package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;

import java.util.ArrayList;
import java.util.List;

/**
 * Organización cliente de la consultora que solicita perfiles para cubrir
 * puestos de trabajo vacantes TICs.
 */

@Entity
@SQLDelete(sql = "UPDATE empresa SET eliminado = true WHERE id = ?")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Empresa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(length = 1000)
    private String descripcion;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminado = false;

    @OneToMany(mappedBy = "empresa")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Puesto> puestos = new ArrayList<>();
}
