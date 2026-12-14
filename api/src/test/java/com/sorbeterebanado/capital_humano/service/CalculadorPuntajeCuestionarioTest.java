package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.Evaluacion;
import com.sorbeterebanado.capital_humano.domain.Factor;
import com.sorbeterebanado.capital_humano.domain.Pregunta;
import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.domain.PuestoCompetencia;
import com.sorbeterebanado.capital_humano.domain.Respuesta;
import com.sorbeterebanado.capital_humano.domain.ResultadoCompetencia;
import com.sorbeterebanado.capital_humano.domain.ResultadoFactor;
import com.sorbeterebanado.capital_humano.dto.ResultadoCompetenciaDTO;
import com.sorbeterebanado.capital_humano.exception.EstadoCuestionarioInvalidoException;
import com.sorbeterebanado.capital_humano.repository.dao.PuestoCompetenciaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.RespuestaDAO;
import com.sorbeterebanado.capital_humano.repository.dao.ResultadoCompetenciaDAO;
import com.sorbeterebanado.capital_humano.service.strategy.IEstrategiaCalculoPuntaje;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CalculadorPuntajeCuestionarioTest {
    private static final long CUESTIONARIO_ID = 5L;
    private static final long PUESTO_ID = 77L;

    @Mock
    private IEstrategiaCalculoPuntaje estrategia;
    @Mock
    private RespuestaDAO respuestaDAO;
    @Mock
    private ResultadoCompetenciaDAO resultadoCompetenciaDAO;
    @Mock
    private PuestoCompetenciaDAO puestoCompetenciaDAO;
    @Captor
    private ArgumentCaptor<List<Respuesta>> respuestasPorFactor;
    @Captor
    private ArgumentCaptor<List<ResultadoFactor>> factoresPorCompetencia;
    @Captor
    private ArgumentCaptor<Set<ResultadoCompetencia>> insertados;
    @Captor
    private ArgumentCaptor<List<ResultadoCompetencia>> resultadosAEstrategia;
    @Captor
    private ArgumentCaptor<List<PuestoCompetencia>> requisitosAEstrategia;

    private CalculadorPuntajeCuestionario calculador;
    private Cuestionario cuestionario;

    private Competencia beta;
    private Competencia zeta;
    private Factor f1;
    private Factor f2;
    private Factor f3;

    @BeforeEach
    void setUp() {
        calculador = new CalculadorPuntajeCuestionario(estrategia, respuestaDAO, resultadoCompetenciaDAO,
                puestoCompetenciaDAO);
        Puesto puesto = Puesto.builder().id(PUESTO_ID).nombre("Dev").build();
        cuestionario = Cuestionario.builder().id(CUESTIONARIO_ID)
                .evaluacion(Evaluacion.builder().puesto(puesto).build()).build();
        beta = Competencia.builder().id(1L).nombre("beta").build();
        zeta = Competencia.builder().id(2L).nombre("Zeta").build();
        f1 = Factor.builder().id(10L).nroOrden(2).competencia(beta).build();
        f2 = Factor.builder().id(11L).nroOrden(1).competencia(beta).build();
        f3 = Factor.builder().id(20L).nroOrden(1).competencia(zeta).build();
    }

    private static Respuesta respuesta(long idPregunta, Factor factor) {
        return Respuesta.builder().pregunta(Pregunta.builder().id(idPregunta).factor(factor).build()).build();
    }

    private void dadoRespuestas(Respuesta... respuestas) {
        when(respuestaDAO.buscarPorCuestionario(CUESTIONARIO_ID)).thenReturn(new LinkedHashSet<>(List.of(respuestas)));
    }

    /** Puntaje de un factor = id del factor; de una competencia = suma de sus factores. */
    private void dadoEstrategiaDeterminista(BigDecimal puntajeCuestionario) {
        when(estrategia.calcularPuntajeFactor(anyList())).thenAnswer(inv -> {
            List<Respuesta> respuestas = inv.getArgument(0);
            return BigDecimal.valueOf(respuestas.get(0).getPregunta().getFactor().getId());
        });
        when(estrategia.calcularPuntajeCompetencia(anyList())).thenAnswer(inv -> {
            List<ResultadoFactor> factores = inv.getArgument(0);
            return factores.stream().map(ResultadoFactor::getPuntaje).reduce(BigDecimal.ZERO, BigDecimal::add);
        });
        when(estrategia.calcularPuntajeCuestionario(anyList(), anyList())).thenReturn(puntajeCuestionario);
    }

    @Test
    void calcularResultados_agrupaPorCompetenciaYFactorOrdenado_delegaEnLaEstrategiaYPersiste() {
        Respuesta rA = respuesta(1, f1);
        Respuesta rB = respuesta(2, f2);
        Respuesta rC = respuesta(3, f3);
        Respuesta rD = respuesta(4, f1);
        PuestoCompetencia requisito = PuestoCompetencia.builder().puntajeMinimo(5).build();
        dadoRespuestas(rA, rB, rC, rD);
        dadoEstrategiaDeterminista(new BigDecimal("7.50"));
        when(resultadoCompetenciaDAO.insertarLote(any())).thenReturn(true);
        when(puestoCompetenciaDAO.buscarPorPuesto(PUESTO_ID)).thenReturn(Set.of(requisito));

        List<ResultadoCompetenciaDTO> dtos = calculador.calcularResultados(cuestionario);

        verify(estrategia, times(3)).calcularPuntajeFactor(respuestasPorFactor.capture());
        verify(estrategia, times(2)).calcularPuntajeCompetencia(factoresPorCompetencia.capture());
        verify(resultadoCompetenciaDAO).insertarLote(insertados.capture());
        verify(estrategia).calcularPuntajeCuestionario(resultadosAEstrategia.capture(), requisitosAEstrategia.capture());

        List<ResultadoCompetencia> resultados = cuestionario.getResultadosCompetencia();
        ResultadoCompetencia resBeta = resultados.get(0);
        ResultadoCompetencia resZeta = resultados.get(1);
        assertAll(

                () -> assertEquals(List.of(List.of(rB), List.of(rA, rD), List.of(rC)), respuestasPorFactor.getAllValues()),
                () -> assertEquals(2, resultados.size()),
                () -> assertEquals(beta, resBeta.getCompetencia()),
                () -> assertEquals(zeta, resZeta.getCompetencia()),
                () -> assertEquals(List.of(11L, 10L),
                        resBeta.getResultadosFactor().stream().map(rf -> rf.getFactor().getId()).toList()),
                () -> assertEquals(List.of(20L),
                        resZeta.getResultadosFactor().stream().map(rf -> rf.getFactor().getId()).toList()),

                () -> assertSame(cuestionario, resBeta.getCuestionario()),
                () -> assertSame(cuestionario, resZeta.getCuestionario()),
                () -> assertTrue(resBeta.getResultadosFactor().stream()
                        .allMatch(rf -> rf.getResultadoCompetencia() == resBeta)),
                () -> assertSame(resZeta, resZeta.getResultadosFactor().get(0).getResultadoCompetencia()),

                () -> assertEquals(0, new BigDecimal("11").compareTo(resBeta.getResultadosFactor().get(0).getPuntaje())),
                () -> assertEquals(0, new BigDecimal("10").compareTo(resBeta.getResultadosFactor().get(1).getPuntaje())),
                () -> assertEquals(0, new BigDecimal("21").compareTo(resBeta.getPuntaje())),
                () -> assertEquals(0, new BigDecimal("20").compareTo(resZeta.getPuntaje())),
                () -> assertEquals(List.of(2, 1), factoresPorCompetencia.getAllValues().stream().map(List::size).toList()),

                () -> assertEquals(List.of(resBeta, resZeta), List.copyOf(insertados.getValue())),
                () -> assertEquals(List.of(resBeta, resZeta), resultadosAEstrategia.getValue()),
                () -> assertEquals(List.of(requisito), requisitosAEstrategia.getValue()),
                () -> assertEquals(new BigDecimal("7.50"), cuestionario.getPuntajeObtenido()),

                () -> assertEquals(List.of("beta", "Zeta"), dtos.stream().map(ResultadoCompetenciaDTO::competenciaNombre).toList()),
                () -> assertEquals(0, new BigDecimal("21").compareTo(dtos.get(0).puntaje())),
                () -> assertEquals(0, new BigDecimal("20").compareTo(dtos.get(1).puntaje())));
    }

    @Test
    void calcularResultados_respetaElOrdenDeLlamadasConLosColaboradores() {
        dadoRespuestas(respuesta(1, f1));
        when(resultadoCompetenciaDAO.insertarLote(any())).thenReturn(true);

        calculador.calcularResultados(cuestionario);

        InOrder orden = inOrder(respuestaDAO, estrategia, resultadoCompetenciaDAO, puestoCompetenciaDAO);
        orden.verify(respuestaDAO).buscarPorCuestionario(CUESTIONARIO_ID);
        orden.verify(estrategia).calcularPuntajeFactor(anyList());
        orden.verify(estrategia).calcularPuntajeCompetencia(anyList());
        orden.verify(resultadoCompetenciaDAO).insertarLote(any());
        orden.verify(puestoCompetenciaDAO).buscarPorPuesto(PUESTO_ID);
        orden.verify(estrategia).calcularPuntajeCuestionario(anyList(), anyList());
    }

    @Test
    void calcularResultados_unaSolaCompetenciaConUnSoloFactor_generaUnResultado() {
        dadoRespuestas(respuesta(1, f3), respuesta(2, f3));
        dadoEstrategiaDeterminista(BigDecimal.TEN);
        when(resultadoCompetenciaDAO.insertarLote(any())).thenReturn(true);

        List<ResultadoCompetenciaDTO> dtos = calculador.calcularResultados(cuestionario);

        assertAll(
                () -> assertEquals(1, cuestionario.getResultadosCompetencia().size()),
                () -> assertEquals(1, cuestionario.getResultadosCompetencia().get(0).getResultadosFactor().size()),
                () -> assertEquals(1, dtos.size()),
                () -> assertEquals("Zeta", dtos.get(0).competenciaNombre()),
                () -> assertEquals(BigDecimal.TEN, cuestionario.getPuntajeObtenido()));
        verify(estrategia).calcularPuntajeFactor(respuestasPorFactor.capture());
        assertEquals(2, respuestasPorFactor.getValue().size());
    }

    @Test
    void calcularResultados_sinRespuestas_noPersisteResultadosPeroCalculaElPuntajeDelCuestionario() {
        when(estrategia.calcularPuntajeCuestionario(anyList(), anyList())).thenReturn(BigDecimal.ZERO);

        List<ResultadoCompetenciaDTO> dtos = calculador.calcularResultados(cuestionario);

        assertAll(
                () -> assertTrue(dtos.isEmpty()),
                () -> assertTrue(cuestionario.getResultadosCompetencia().isEmpty()),
                () -> assertEquals(BigDecimal.ZERO, cuestionario.getPuntajeObtenido()));
        verify(resultadoCompetenciaDAO, never()).insertarLote(any());
        verify(estrategia, never()).calcularPuntajeFactor(anyList());
        verify(estrategia, never()).calcularPuntajeCompetencia(anyList());
        verify(estrategia).calcularPuntajeCuestionario(List.of(), List.of());
    }

    @Test
    void calcularResultados_insertarLoteDevuelveFalse_lanzaIllegalStateYNoCalculaPuntajeFinal() {
        dadoRespuestas(respuesta(1, f1));
        when(resultadoCompetenciaDAO.insertarLote(any())).thenReturn(false);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> calculador.calcularResultados(cuestionario));

        assertAll(
                () -> assertEquals("No se pudieron persistir los resultados del cuestionario 5", ex.getMessage()),
                () -> assertNull(cuestionario.getPuntajeObtenido()));
        verifyNoInteractions(puestoCompetenciaDAO);
        verify(estrategia, never()).calcularPuntajeCuestionario(anyList(), anyList());
    }

    @Test
    void calcularResultados_resultadosYaCalculados_lanzaEstadoInvalidoSinConsultarNada() {
        cuestionario.getResultadosCompetencia().add(new ResultadoCompetencia());

        EstadoCuestionarioInvalidoException ex = assertThrows(EstadoCuestionarioInvalidoException.class,
                () -> calculador.calcularResultados(cuestionario));

        assertEquals("Los resultados del cuestionario 5 ya fueron calculados", ex.getMessage());
        verifyNoInteractions(respuestaDAO, resultadoCompetenciaDAO, puestoCompetenciaDAO, estrategia);
    }
}
