package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "consultor")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Consultor {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 15)
    private String username;

    // Largo 20 según el requerimiento de los CU. Si se persiste un hash (ej. BCrypt = 60 chars), ampliar a más.
    @Column(nullable = false, length = 20)
    private String password;
}
