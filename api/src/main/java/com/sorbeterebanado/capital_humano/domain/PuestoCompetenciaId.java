package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;

@Embeddable
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PuestoCompetenciaId implements Serializable {
    private Long puestoId;
    private Long competenciaId;
}
