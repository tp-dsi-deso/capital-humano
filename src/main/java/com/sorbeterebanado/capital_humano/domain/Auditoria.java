package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Registra eventos sobre operaciones de entidades clave (FACTOR, COMPETENCIA,
 * PREGUNTA, PUESTO)
 * (ALTA, MODIFICACION, BAJA) realizadas por consultores en el sistema.
 */

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Auditoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime fechaHora = LocalDateTime.now();

    @Column(nullable = false, updatable = false)
    private String usuarioIdLdap;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private TipoOperacionAuditoria operacion;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private EntidadAuditable entidadAfectada;

    @Column(nullable = false, updatable = false)
    private Long codigoEntidadAfectada;
}