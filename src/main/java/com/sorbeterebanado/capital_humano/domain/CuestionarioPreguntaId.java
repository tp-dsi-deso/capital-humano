package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CuestionarioPreguntaId implements Serializable {
    private Long cuestionarioId;
    private Long preguntaId;
}
