package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

/**
 * Usuario operador del sistema con permisos para gestionar entidades clave,
 * crear evaluaciones y emitir reportes de orden de mérito.
 */

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Consultor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 100)
    private String apellido;

    @Column(length = 150)
    private String email;

    @Column(length = 50)
    private String rol;

    @Column(nullable = false, unique = true, length = 15)
    private String usuarioIdLdap;

    // Almacena el hash BCrypt (60 caracteres); la contraseña ingresada se valida con máx. 20 en el DTO.
    @Column(nullable = false, length = 100)
    private String password;
}
