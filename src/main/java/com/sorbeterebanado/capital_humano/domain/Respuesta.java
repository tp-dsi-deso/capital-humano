package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Registro de la opción elegida por el candidato para una pregunta del
 * cuestionario.
 * Almacena la marca temporal de confirmación y asegura una única respuesta por
 * pregunta.
 */

@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_cuestionario_pregunta_respuesta", columnNames = {"cuestionario_id", "pregunta_id" }))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Respuesta {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "respuesta_seq")
    @SequenceGenerator(name = "respuesta_seq", sequenceName = "respuesta_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false)
    @Builder.Default
    private LocalDateTime fechaHoraRespuesta = LocalDateTime.now();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cuestionario_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Cuestionario cuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pregunta_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Pregunta pregunta;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "opcion_elegida_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Opcion opcionElegida;
}