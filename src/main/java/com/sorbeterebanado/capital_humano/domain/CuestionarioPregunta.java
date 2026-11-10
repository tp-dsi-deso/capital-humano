package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "cuestionario_pregunta")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CuestionarioPregunta {
    @EmbeddedId
    private CuestionarioPreguntaId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("cuestionarioId")
    @JoinColumn(name = "cuestionario_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Cuestionario cuestionario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("preguntaId")
    @JoinColumn(name = "pregunta_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Pregunta pregunta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "opcion_elegida_id")
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Opcion opcionElegida;
}
