package com.sorbeterebanado.capital_humano.domain;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.hibernate.annotations.SQLDelete;

import java.util.ArrayList;
import java.util.List;

/**
 * Función o perfil laboral solicitado por una empresa que define el puntaje
 * mínimo requerido por competencia para los candidatos evaluados.
 */
@Entity
@SQLDelete(sql = "UPDATE puesto SET eliminado = true WHERE id = ?")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Puesto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nombre;

    @Column(nullable = false, length = 1000)
    private String descripcion;

    @Column(nullable = false)
    @Builder.Default
    private boolean eliminado = false;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Empresa empresa;

    @OneToMany(mappedBy = "puesto", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<PuestoCompetencia> competencias = new ArrayList<>();

    /**
     * Devuelve las competencias requeridas por el puesto que no cumplen las
     * condiciones mínimas para ser evaluadas.
     */
    public List<Competencia> obtenerCompetenciasNoEvaluables() {
        if (this.competencias == null) {
            return List.of();
        }
        return this.competencias.stream()
                .map(PuestoCompetencia::getCompetencia)
                .filter(c -> c != null && !c.tieneFactoresValidos())
                .toList();
    }

    /**
     * Indica si el puesto está activo, tiene al menos una competencia requerida
     * y todas ellas son evaluables.
     */
    public boolean esEvaluable() {
        if (this.eliminado || this.competencias == null || this.competencias.isEmpty()) {
            return false;
        }
        return this.competencias.stream()
                .allMatch(pc -> pc != null
                        && pc.getCompetencia() != null
                        && pc.getCompetencia().tieneFactoresValidos());
    }

    public PuestoCompetencia agregarCompetencia(Competencia competencia, Integer puntajeMinimo) {
        PuestoCompetencia requisito = PuestoCompetencia.builder()
                .id(new PuestoCompetenciaId(this.id, competencia.getId()))
                .puesto(this)
                .competencia(competencia)
                .puntajeMinimo(puntajeMinimo)
                .build();
        competencias.add(requisito);
        return requisito;
    }
}
