package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Proceso de evaluación generado por un consultor para un puesto específico,
 * que agrupa los cuestionarios individuales asignados a uno o más candidatos.
 */
@Entity
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Evaluacion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "consultor_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Consultor consultor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "puesto_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Puesto puesto;

    @OneToMany(mappedBy = "evaluacion", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Cuestionario> cuestionarios = new ArrayList<>();

    public Cuestionario agregarCuestionario(
            Candidato candidato,
            String claveIngreso,
            ConfiguracionGeneral configuracion) {
        Cuestionario cuestionario = Cuestionario.builder()
                .candidato(candidato)
                .claveIngreso(claveIngreso)
                .fechaCreacion(this.fechaCreacion)
                .evaluacion(this)
                .configuracion(configuracion)
                .build();
        this.cuestionarios.add(cuestionario);
        return cuestionario;
    }
}
