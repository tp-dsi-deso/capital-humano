package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.SQLDelete;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;


/**
 * Representa a un postulante importado desde un archivo externo el sistema para
 * participar
 * en procesos de evaluación.
 */

@Entity
@SQLDelete(sql = "UPDATE candidato SET eliminado = true WHERE nro = ?")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Candidato {
    public static final List<String> TIPOS_DOCUMENTO_VALIDOS = List.of("DNI", "LE", "LC", "PP");
    
    @Id
    private Long nro;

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

    /**
     * Indica si el tipo de documento ingresado pertenece al conjunto de valores
     * admitidos por el sistema (ignorando espacios en los extremos y mayúsculas).
     *
     * @param tipoDoc tipo de documento a validar.
     * @return {@code true} si está dentro de {@link #TIPOS_DOCUMENTO_VALIDOS};
     *         {@code false} si es {@code null} o no corresponde a un tipo válido.
     */
     public static boolean esTipoDocumentoValido(String tipoDoc) {
        return tipoDoc != null
                && TIPOS_DOCUMENTO_VALIDOS.contains(tipoDoc.trim().toUpperCase(Locale.ROOT));
    }
}
