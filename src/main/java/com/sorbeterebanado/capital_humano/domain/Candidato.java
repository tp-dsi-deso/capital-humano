package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;

import java.time.LocalDate;

/**
 * Representa a un postulante importado desde un archivo externo el sistema para
 * participar
 * en procesos de evaluación.
 */

@Entity
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_candidato_documento", columnNames = { "tipo_doc", "nro_doc" }))
@SQLDelete(sql = "UPDATE candidato SET eliminado = true WHERE nro_candidato = ?")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Candidato {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String apellido;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(nullable = false, length = 20)
    private String tipoDoc;

    @Column(nullable = false, length = 20)
    private String nroDoc;

    private LocalDate fechaNacimiento;

    @Column(length = 30)
    private String genero;

    @Column(length = 60)
    private String nacionalidad;

    @Column(length = 150)
    private String email;

    @Column(length = 100)
    private String escolaridad;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminado = false;
}
