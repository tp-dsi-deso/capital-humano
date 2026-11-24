package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "auditoria")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Auditoria {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int codigo;

    @Column(name = "fecha_hora", nullable = false, updatable = false)
    private LocalDateTime fechaHora;

    @Column(name = "usuario_id_ldap", nullable = false, updatable = false)
    private String usuarioIdLdap;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, updatable = false, length = 20)
    private TipoOperacionAuditoria operacion;

    @Enumerated(EnumType.STRING)
    @Column(name = "entidad_afectada", nullable = false, updatable = false, length = 20)
    private EntidadAuditable entidadAfectada;

    @Column(name = "codigo_entidad_afectada", nullable = false, updatable = false)
    private int codigoEntidadAfectada;
}