package com.sorbeterebanado.capital_humano.domain;

import com.sorbeterebanado.capital_humano.domain.state.EstadoCuestionarioState;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Sesión de examen asignada a un candidato para un puesto específico.
 * Gestiona el ciclo de vida del test (ACTIVO, EN_PROCESO, COMPLETO, INCOMPLETO,
 * SIN_CONTESTAR)
 * y su acceso seguro mediante clave de ingreso única para cada candidato.
 */

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Table(uniqueConstraints = @UniqueConstraint(name = "uk_evaluacion_candidato", columnNames = { "evaluacion_id",
        "candidato_id" }))
public class Cuestionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoCuestionario estado = EstadoCuestionario.ACTIVO;

    @Column(nullable = false, updatable = false)
    @Builder.Default
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    private LocalDateTime fechaPrimerIngreso;

    private LocalDateTime fechaUltimoIngreso;

    private LocalDateTime fechaHoraFinalizacion;

    @Column(nullable = false, unique = true, updatable = false, length = 8)
    private String claveIngreso;

    @Column(nullable = false)
    @Builder.Default
    private int cantAccesos = 0;

    @Column(precision = 8, scale = 2)
    private BigDecimal puntajeObtenido;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidato_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Candidato candidato;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "evaluacion_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private Evaluacion evaluacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "configuracion_id", nullable = false)
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private ConfiguracionGeneral configuracion;

    @OneToMany(mappedBy = "cuestionario", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("numeroBloque ASC")
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<BloquePreguntas> bloques = new ArrayList<>();
    @OneToMany(mappedBy = "cuestionario", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<Respuesta> respuestas = new ArrayList<>();

    @OneToMany(mappedBy = "cuestionario", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    @ToString.Exclude
    @EqualsAndHashCode.Exclude
    private List<ResultadoCompetencia> resultadosCompetencia = new ArrayList<>();

    public EstadoCuestionarioState estadoActual() { return EstadoCuestionarioState.de(estado); }
    public void iniciar(LocalDateTime ahora)   { estadoActual().iniciar(this, ahora); }
    public void reanudar(LocalDateTime ahora)  { estadoActual().reanudar(this, ahora); }
    public void responder()                    { estadoActual().responder(this); }
    public void finalizar(LocalDateTime ahora) { estadoActual().finalizar(this, ahora); }
    public void caducar(LocalDateTime ahora)   { estadoActual().caducar(this, ahora); }
    public void incrementarAccesos()           { this.cantAccesos++; }
    public void agregarRespuesta(Respuesta r)  { r.setCuestionario(this); respuestas.add(r); }
    public void agregarResultadoCompetencia(ResultadoCompetencia rc) { rc.setCuestionario(this); resultadosCompetencia.add(rc); }
    public Puesto puestoEvaluado()             { return evaluacion.getPuesto(); }
    /**
     * Asocia un bloque de preguntas al cuestionario manteniendo sincronizados
     * ambos lados de la relación bidireccional.
     *
     * @param bloque bloque de preguntas a agregar; si es {@code null} no realiza
     *               cambios.
     */
    public void agregarBloque(BloquePreguntas bloque) {
        if (bloque == null) {
            return;
        }
        if (this.bloques == null) {
            this.bloques = new ArrayList<>();
        }
        bloque.setCuestionario(this);
        this.bloques.add(bloque);
    }
}
