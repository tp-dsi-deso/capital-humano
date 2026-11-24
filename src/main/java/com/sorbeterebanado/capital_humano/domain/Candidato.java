package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;

import java.time.LocalDate;

@Entity
@Table(name = "candidato")
@SQLDelete(sql = "UPDATE candidato SET eliminado = true WHERE nro = ?")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Candidato {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "nro")
    private Long nro;

    @Column(nullable = false, length = 100)
    private String apellido;

    @Column(nullable = false, length = 100)
    private String nombre;

    @Column(name = "tipo_doc", nullable = false, length = 20)
    private String tipoDoc;

    @Column(name = "nro_doc", nullable = false, length = 20)
    private String nroDoc;

    @Column(name = "fecha_nacimiento")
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
