package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.BloquePreguntas;
import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.domain.ConfiguracionGeneral;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.Empresa;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.Evaluacion;
import com.sorbeterebanado.capital_humano.domain.Opcion;
import com.sorbeterebanado.capital_humano.domain.Pregunta;
import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.domain.Respuesta;
import com.sorbeterebanado.capital_humano.dto.BloquePreguntasDTO;
import com.sorbeterebanado.capital_humano.dto.CuestionarioCerradoDTO;
import com.sorbeterebanado.capital_humano.dto.CuestionarioFinalizadoDTO;
import com.sorbeterebanado.capital_humano.dto.EstadoSesionCuestionarioDTO;
import com.sorbeterebanado.capital_humano.dto.EstadoSesionCuestionarioDTO.TipoEstadoSesion;
import com.sorbeterebanado.capital_humano.dto.InstruccionesCuestionarioDTO;
import com.sorbeterebanado.capital_humano.dto.MotivoCierre;
import com.sorbeterebanado.capital_humano.dto.OpcionCuestionarioDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaCuestionarioDTO;
import com.sorbeterebanado.capital_humano.dto.RespuestaDTO;
import com.sorbeterebanado.capital_humano.dto.ResultadoEnvioBloqueDTO;
import com.sorbeterebanado.capital_humano.dto.ResumenReanudacionDTO;
import com.sorbeterebanado.capital_humano.exception.BloqueInvalidoException;
import com.sorbeterebanado.capital_humano.exception.CuestionarioCerradoException;
import com.sorbeterebanado.capital_humano.exception.CuestionarioNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.EstadoCuestionarioInvalidoException;
import com.sorbeterebanado.capital_humano.repository.dao.ConfiguracionDAO;
import com.sorbeterebanado.capital_humano.repository.dao.CuestionarioDAO;
import com.sorbeterebanado.capital_humano.repository.dao.RespuestaDAO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.withSettings;

@ExtendWith(MockitoExtension.class)
class GestorCompletarCuestionarioTest {
    private static final long ID = 5L;
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-06-15T12:00:00Z"), ZoneOffset.UTC);
    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 6, 15, 12, 0);
    private static final LocalDateTime BASE = LocalDateTime.of(2026, 6, 15, 11, 0);
    private static final ConfiguracionGeneral CFG = ConfiguracionGeneral.builder().id(1L)
            .fechaVigenciaDesde(AHORA.minusYears(1)).instruccionesCuestionario("Instrucciones")
            .cantMaxAccesos(3).cantPreguntasPorBloque(2).tiempoMaxActivoMinutos(60).tiempoMaxEnProcesoMinutos(30)
            .build();

    @Mock
    private CuestionarioDAO cuestionarioDAO;
    @Mock
    private RespuestaDAO respuestaDAO;
    @Mock
    private ConfiguracionDAO configuracionDAO;
    @Mock
    private CalculadorPuntajeCuestionario calculador;
    @Captor
    private ArgumentCaptor<Set<Respuesta>> respuestasGuardadas;

    private GestorCompletarCuestionario gestor;

    @BeforeEach
    void setUp() {
        gestor = new GestorCompletarCuestionario(cuestionarioDAO, respuestaDAO, configuracionDAO, calculador, CLOCK);
    }

    enum Op { EVALUAR, INICIAR, REANUDAR, OBTENER, EXPIRAR, GUARDAR }

    private void invocar(Op op) {
        switch (op) {
            case EVALUAR -> gestor.evaluarEstadoSesion(ID);
            case INICIAR -> gestor.iniciarCuestionario(ID);
            case REANUDAR -> gestor.reanudarCuestionario(ID);
            case OBTENER -> gestor.obtenerBloqueActual(ID);
            case EXPIRAR -> gestor.registrarExpiracion(ID);
            case GUARDAR -> gestor.guardarRespuestasBloque(ID, 1,
                    List.of(new RespuestaDTO(1L, 11L), new RespuestaDTO(2L, 21L)));
        }
    }

    private static Opcion op(long id, Integer orden) {
        return Opcion.builder().id(id).ordenVisualizacion(orden).descripcion("Opción " + id).ponderacion(1).build();
    }

    private static Pregunta preg(long id, Opcion... opciones) {
        return Pregunta.builder().id(id).enunciado("Enunciado " + id).opciones(new ArrayList<>(List.of(opciones)))
                .build();
    }

    private static BloquePreguntas bloque(int numero, boolean completado, Pregunta... preguntas) {
        return BloquePreguntas.builder().numeroBloque(numero).completado(completado)
                .preguntas(new ArrayList<>(List.of(preguntas))).build();
    }

    /** Bloque 1: preguntas 1 y 2 (opciones desordenadas a propósito). */
    private static BloquePreguntas b1(boolean completado) {
        return bloque(1, completado,
                preg(1, op(13, 3), op(11, 1), op(12, 2)),
                preg(2, op(21, 2), op(22, 1)));
    }

    /** Bloque 2: preguntas 3 y 4 (una opción sin orden de visualización). */
    private static BloquePreguntas b2(boolean completado) {
        return bloque(2, completado,
                preg(3, op(31, 1), op(32, null)),
                preg(4, op(42, 2), op(41, 1)));
    }

    private static Cuestionario cuestionario(EstadoCuestionario estado, BloquePreguntas... bloques) {
        Empresa empresa = Empresa.builder().id(1L).nombre("Acme").build();
        Puesto puesto = Puesto.builder().id(7L).nombre("Dev").empresa(empresa).build();
        Candidato candidato = Candidato.builder().nro(1L).nombre("Ana").apellido("Pérez").tipoDoc("DNI")
                .nroDoc("123").build();
        Cuestionario real = Cuestionario.builder().id(ID).estado(estado).fechaCreacion(AHORA.minusMinutes(5))
                .fechaPrimerIngreso(estado == EstadoCuestionario.EN_PROCESO ? AHORA.minusMinutes(10) : null)
                .claveIngreso("ABCD1234").cantAccesos(1).candidato(candidato)
                .evaluacion(Evaluacion.builder().puesto(puesto).build()).configuracion(CFG).build();
        for (BloquePreguntas b : bloques) {
            real.agregarBloque(b);
        }
        return real;
    }

    private static Cuestionario estandar(EstadoCuestionario estado) {
        return cuestionario(estado, b1(false), b2(false));
    }

    /**
     * Espía del cuestionario con las transiciones de estado anuladas: así se prueba qué le pide el gestor al
     * cuestionario sin depender de la implementación de cada estado. El espía es lenient (no falla por stubs no usados).
     */
    private static Cuestionario espia(Cuestionario real) {
        Cuestionario spy = mock(Cuestionario.class,
                withSettings().spiedInstance(real).defaultAnswer(CALLS_REAL_METHODS).lenient());
        doNothing().when(spy).iniciar(any());
        doNothing().when(spy).reanudar(any());
        doNothing().when(spy).finalizar(any());
        doNothing().when(spy).caducar(any());
        doNothing().when(spy).responder();
        return spy;
    }

    private static Cuestionario espia(EstadoCuestionario estado) {
        return espia(estandar(estado));
    }

    private void dadoCuestionario(Cuestionario c) {
        when(cuestionarioDAO.bloquearPorId(ID)).thenReturn(c);
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(c);
        when(configuracionDAO.buscarConfiguracionVigente(AHORA)).thenReturn(CFG);
    }

    private static OpcionCuestionarioDTO odto(long id, int orden) {
        return new OpcionCuestionarioDTO(id, orden, "Opción " + id);
    }

    private static PreguntaCuestionarioDTO pdto(long id, int correlativo, List<OpcionCuestionarioDTO> opciones) {
        return new PreguntaCuestionarioDTO(id, correlativo, "Enunciado " + id, opciones);
    }

    private static List<PreguntaCuestionarioDTO> preguntasBloque1() {
        return List.of(
                pdto(1, 1, List.of(odto(11, 1), odto(12, 2), odto(13, 3))),
                pdto(2, 2, List.of(odto(22, 1), odto(21, 2))));
    }

    private static List<PreguntaCuestionarioDTO> preguntasBloque2() {
        return List.of(
                pdto(3, 3, List.of(odto(31, 1), odto(32, 0))),
                pdto(4, 4, List.of(odto(41, 1), odto(42, 2))));
    }

    private static BloquePreguntasDTO bloqueDto(int numero, int inicial, long restante, int accesoActual,
            List<PreguntaCuestionarioDTO> preguntas) {
        return new BloquePreguntasDTO(ID, "Ana Pérez", "Dev", "Acme", "DNI", "123", numero, 2, inicial, 4, restante,
                accesoActual, 3, preguntas);
    }

    private CuestionarioCerradoDTO assertLanzaCerrado(Op op) {
        return assertThrows(CuestionarioCerradoException.class, () -> invocar(op)).getCierre();
    }

    private static void verificarSinTransiciones(Cuestionario c) {
        verify(c, never()).iniciar(any());
        verify(c, never()).reanudar(any());
        verify(c, never()).responder();
        verify(c, never()).finalizar(any());
    }

    @ParameterizedTest
    @EnumSource(Op.class)
    void operacion_bloquearPorIdDevuelveNull_lanzaNoEncontradoSinConsultarNada(Op op) {
        when(cuestionarioDAO.bloquearPorId(ID)).thenReturn(null);

        CuestionarioNoEncontradoException ex = assertThrows(CuestionarioNoEncontradoException.class,
                () -> invocar(op));

        assertEquals("No existe el cuestionario 5", ex.getMessage());
        verify(cuestionarioDAO, never()).buscarPorId(anyLong());
        verifyNoInteractions(configuracionDAO, respuestaDAO, calculador);
    }

    @ParameterizedTest
    @EnumSource(Op.class)
    void operacion_buscarPorIdDevuelveNull_lanzaNoEncontrado(Op op) {
        when(cuestionarioDAO.bloquearPorId(ID)).thenReturn(estandar(EstadoCuestionario.ACTIVO));
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(null);

        CuestionarioNoEncontradoException ex = assertThrows(CuestionarioNoEncontradoException.class,
                () -> invocar(op));

        assertEquals("No existe el cuestionario 5", ex.getMessage());
        verifyNoInteractions(configuracionDAO, respuestaDAO, calculador);
    }

    @ParameterizedTest
    @EnumSource(Op.class)
    void operacion_sinConfiguracionVigente_lanzaIllegalState(Op op) {
        Cuestionario c = espia(EstadoCuestionario.EN_PROCESO);
        when(cuestionarioDAO.bloquearPorId(ID)).thenReturn(c);
        when(cuestionarioDAO.buscarPorId(ID)).thenReturn(c);
        when(configuracionDAO.buscarConfiguracionVigente(AHORA)).thenReturn(null);

        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> invocar(op));

        assertEquals("No hay una ConfiguracionGeneral vigente", ex.getMessage());
        verify(cuestionarioDAO, never()).actualizar(any());
        verifyNoInteractions(respuestaDAO, calculador);
    }

    static Stream<Arguments> cierresInferidosParaIncompleto() {
        LocalDateTime limiteConTolerancia = BASE.plusMinutes(30).minusSeconds(30);
        return Stream.of(
                Arguments.of(3, BASE, BASE.plusMinutes(20), MotivoCierre.ACCESOS_AGOTADOS),
                Arguments.of(3, BASE, limiteConTolerancia.minusSeconds(1), MotivoCierre.ACCESOS_AGOTADOS),
                Arguments.of(3, BASE, limiteConTolerancia, MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO),
                Arguments.of(3, BASE, BASE.plusMinutes(30), MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO),
                Arguments.of(2, BASE, BASE.plusMinutes(20), MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO),
                Arguments.of(3, BASE, null, MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO),
                Arguments.of(3, null, BASE.plusMinutes(20), MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO));
    }

    @ParameterizedTest
    @MethodSource("cierresInferidosParaIncompleto")
    void evaluarEstadoSesion_incompleto_infiereElMotivoSegunAccesosYTolerancia(int accesos, LocalDateTime inicio,
            LocalDateTime fin, MotivoCierre esperado) {
        Cuestionario c = espia(EstadoCuestionario.INCOMPLETO);
        c.setCantAccesos(accesos);
        c.setFechaPrimerIngreso(inicio);
        c.setFechaHoraFinalizacion(fin);
        dadoCuestionario(c);

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertAll(
                () -> assertEquals(TipoEstadoSesion.CERRADO, dto.tipo()),
                () -> assertEquals(esperado, dto.cierre().motivo()),
                () -> assertEquals(esperado.getMensaje(), dto.cierre().mensaje()),
                () -> assertEquals(EstadoCuestionario.INCOMPLETO, dto.cierre().estado()));
        verify(cuestionarioDAO, never()).actualizar(any());
        verify(c, never()).caducar(any());
    }

    @ParameterizedTest
    @MethodSource("estadosCerradosYMotivo")
    void evaluarEstadoSesion_completoYSinContestar_devuelveCierreSinModificar(EstadoCuestionario estado,
            MotivoCierre esperado) {
        Cuestionario c = espia(estado);
        dadoCuestionario(c);

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertAll(
                () -> assertEquals(TipoEstadoSesion.CERRADO, dto.tipo()),
                () -> assertEquals(esperado, dto.cierre().motivo()),
                () -> assertEquals(estado, dto.cierre().estado()),
                () -> assertNull(dto.instrucciones()),
                () -> assertNull(dto.resumenReanudacion()));
        verify(cuestionarioDAO, never()).actualizar(any());
    }

    static Stream<Arguments> estadosCerradosYMotivo() {
        return Stream.of(
                Arguments.of(EstadoCuestionario.SIN_CONTESTAR, MotivoCierre.TIEMPO_ACTIVO_VENCIDO),
                Arguments.of(EstadoCuestionario.COMPLETO, MotivoCierre.CUESTIONARIO_COMPLETADO),
                Arguments.of(EstadoCuestionario.INCOMPLETO, MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO));
    }

    @Test
    void evaluarEstadoSesion_cerrado_armaElDtoDeCierreCompleto() {
        Cuestionario c = espia(cuestionario(EstadoCuestionario.INCOMPLETO, b1(true), b2(false)));
        c.setCantAccesos(3);
        c.setFechaPrimerIngreso(BASE);
        c.setFechaHoraFinalizacion(BASE.plusMinutes(20));
        dadoCuestionario(c);

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertEquals(new CuestionarioCerradoDTO(ID, EstadoCuestionario.INCOMPLETO, MotivoCierre.ACCESOS_AGOTADOS,
                MotivoCierre.ACCESOS_AGOTADOS.getMensaje(), BASE.plusMinutes(20), "Ana Pérez", "Dev", "Acme", "DNI",
                "123", 30, 60, 3, 3, 1200L, 2, 1, 2), dto.cierre());
    }

    @ParameterizedTest
    @MethodSource("estadosCerradosYMotivo")
    void registrarExpiracion_estadoCerrado_devuelveCierreSinCaducarNiPersistir(EstadoCuestionario estado,
            MotivoCierre esperado) {
        Cuestionario c = espia(estado);
        dadoCuestionario(c);

        CuestionarioCerradoDTO cierre = gestor.registrarExpiracion(ID);

        assertAll(() -> assertEquals(esperado, cierre.motivo()), () -> assertEquals(estado, cierre.estado()));
        verify(c, never()).caducar(any());
        verify(cuestionarioDAO, never()).actualizar(any());
    }

    static Stream<Arguments> operacionesSobreCerrados() {
        List<Arguments> casos = new ArrayList<>();
        for (Op op : new Op[] { Op.INICIAR, Op.REANUDAR, Op.OBTENER, Op.GUARDAR }) {
            estadosCerradosYMotivo().forEach(a -> casos.add(Arguments.of(op, a.get()[0], a.get()[1])));
        }
        return casos.stream();
    }

    @ParameterizedTest(name = "{0} sobre {1}")
    @MethodSource("operacionesSobreCerrados")
    void operacion_sobreCuestionarioCerrado_lanzaCerradoConElMotivoCorrespondiente(Op op, EstadoCuestionario estado,
            MotivoCierre esperado) {
        Cuestionario c = espia(estado);
        dadoCuestionario(c);

        CuestionarioCerradoDTO cierre = assertLanzaCerrado(op);

        assertAll(() -> assertEquals(esperado, cierre.motivo()), () -> assertEquals(estado, cierre.estado()));
        verificarSinTransiciones(c);
        verify(cuestionarioDAO, never()).actualizar(any());
        verifyNoInteractions(respuestaDAO, calculador);
    }

    @Test
    void evaluarEstadoSesion_activoVigente_devuelveInstrucciones() {
        dadoCuestionario(espia(EstadoCuestionario.ACTIVO));

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertAll(
                () -> assertEquals(TipoEstadoSesion.INSTRUCCIONES, dto.tipo()),
                () -> assertEquals(new InstruccionesCuestionarioDTO(ID, "Ana Pérez", "Dev", "Acme", "DNI", "123",
                        30, 3, 2, 2, 4, "Instrucciones"), dto.instrucciones()),
                () -> assertNull(dto.cierre()),
                () -> assertNull(dto.resumenReanudacion()));
        verify(cuestionarioDAO, never()).actualizar(any());
    }

    @Test
    void evaluarEstadoSesion_activoJustoEnElLimiteDelPlazo_sigueVigente() {
        Cuestionario c = espia(EstadoCuestionario.ACTIVO);
        c.setFechaCreacion(AHORA.minusMinutes(60));
        dadoCuestionario(c);

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertEquals(TipoEstadoSesion.INSTRUCCIONES, dto.tipo());
        verify(c, never()).caducar(any());
    }

    @Test
    void evaluarEstadoSesion_activoVencidoPorUnSegundo_caducaYDevuelveCierre() {
        Cuestionario c = espia(EstadoCuestionario.ACTIVO);
        c.setFechaCreacion(AHORA.minusMinutes(60).minusSeconds(1));
        dadoCuestionario(c);

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertAll(
                () -> assertEquals(TipoEstadoSesion.CERRADO, dto.tipo()),
                () -> assertEquals(MotivoCierre.TIEMPO_ACTIVO_VENCIDO, dto.cierre().motivo()));
        verify(c).caducar(AHORA);
        verify(cuestionarioDAO).actualizar(c);
    }

    @Test
    void registrarExpiracion_activo_caducaYDevuelveTiempoActivoVencido() {
        Cuestionario c = espia(EstadoCuestionario.ACTIVO);
        dadoCuestionario(c);

        CuestionarioCerradoDTO cierre = gestor.registrarExpiracion(ID);

        assertEquals(MotivoCierre.TIEMPO_ACTIVO_VENCIDO, cierre.motivo());
        InOrder orden = inOrder(c, cuestionarioDAO);
        orden.verify(c).caducar(AHORA);
        orden.verify(cuestionarioDAO).actualizar(c);
    }

    @Test
    void iniciarCuestionario_activoVigente_iniciaPersisteYDevuelveElPrimerBloque() {
        Cuestionario c = espia(EstadoCuestionario.ACTIVO);
        c.setFechaPrimerIngreso(AHORA);
        dadoCuestionario(c);

        BloquePreguntasDTO dto = gestor.iniciarCuestionario(ID);

        assertEquals(bloqueDto(1, 1, 1800L, 1, preguntasBloque1()), dto);
        InOrder orden = inOrder(c, cuestionarioDAO);
        orden.verify(c).iniciar(AHORA);
        orden.verify(cuestionarioDAO).actualizar(c);
    }

    @Test
    void iniciarCuestionario_conEstadosReales_pasaDeActivoAEnProceso() {
        Cuestionario real = estandar(EstadoCuestionario.ACTIVO);
        dadoCuestionario(real);

        BloquePreguntasDTO dto = gestor.iniciarCuestionario(ID);

        assertAll(
                () -> assertEquals(EstadoCuestionario.EN_PROCESO, real.getEstado()),
                () -> assertEquals(1, dto.numeroBloque()),
                () -> assertEquals(2, dto.totalBloques()));
        verify(cuestionarioDAO).actualizar(real);
    }

    @Test
    void iniciarCuestionario_activoVencido_caducaYLanzaCerradoSinIniciar() {
        Cuestionario c = espia(EstadoCuestionario.ACTIVO);
        c.setFechaCreacion(AHORA.minusMinutes(61));
        dadoCuestionario(c);

        CuestionarioCerradoDTO cierre = assertLanzaCerrado(Op.INICIAR);

        assertEquals(MotivoCierre.TIEMPO_ACTIVO_VENCIDO, cierre.motivo());
        verify(c).caducar(AHORA);
        verify(cuestionarioDAO).actualizar(c);
        verify(c, never()).iniciar(any());
    }

    @Test
    void iniciarCuestionario_enProceso_lanzaEstadoInvalido() {
        Cuestionario c = espia(EstadoCuestionario.EN_PROCESO);
        dadoCuestionario(c);

        EstadoCuestionarioInvalidoException ex = assertThrows(EstadoCuestionarioInvalidoException.class,
                () -> gestor.iniciarCuestionario(ID));

        assertEquals("No se puede iniciar un cuestionario en estado EN_PROCESO", ex.getMessage());
        verify(c, never()).iniciar(any());
        verify(cuestionarioDAO, never()).actualizar(any());
    }

    static Stream<Arguments> operacionesInvalidasEnActivo() {
        return Stream.of(
                Arguments.of(Op.REANUDAR, "No se puede reanudar un cuestionario en estado ACTIVO"),
                Arguments.of(Op.OBTENER, "No se puede obtener el bloque actual de un cuestionario en estado ACTIVO"),
                Arguments.of(Op.GUARDAR, "No se puede responder un cuestionario en estado ACTIVO"));
    }

    @ParameterizedTest
    @MethodSource("operacionesInvalidasEnActivo")
    void operacion_sobreCuestionarioActivo_lanzaEstadoInvalido(Op op, String mensaje) {
        Cuestionario c = espia(EstadoCuestionario.ACTIVO);
        dadoCuestionario(c);

        EstadoCuestionarioInvalidoException ex = assertThrows(EstadoCuestionarioInvalidoException.class,
                () -> invocar(op));

        assertEquals(mensaje, ex.getMessage());
        verificarSinTransiciones(c);
        verify(cuestionarioDAO, never()).actualizar(any());
        verifyNoInteractions(respuestaDAO, calculador);
    }

    private static Cuestionario enProcesoConBloque1Completo() {
        return espia(cuestionario(EstadoCuestionario.EN_PROCESO, b1(true), b2(false)));
    }

    @Test
    void evaluarEstadoSesion_enProcesoVigente_devuelveResumenDeReanudacion() {
        dadoCuestionario(enProcesoConBloque1Completo());

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertAll(
                () -> assertEquals(TipoEstadoSesion.REANUDACION, dto.tipo()),
                () -> assertEquals(new ResumenReanudacionDTO(ID, "Ana Pérez", "Dev", "Acme", "DNI", "123", 1200L, 1,
                        3, 1, 2, 2, "Instrucciones"), dto.resumenReanudacion()),
                () -> assertNull(dto.cierre()),
                () -> assertNull(dto.instrucciones()));
        verify(cuestionarioDAO, never()).actualizar(any());
    }

    @Test
    void evaluarEstadoSesion_enProcesoJustoEnElLimite_tiempoRestanteEsCeroYNoNegativo() {
        Cuestionario c = enProcesoConBloque1Completo();
        c.setFechaPrimerIngreso(AHORA.minusMinutes(30));
        dadoCuestionario(c);

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertAll(
                () -> assertEquals(TipoEstadoSesion.REANUDACION, dto.tipo()),
                () -> assertEquals(0L, dto.resumenReanudacion().tiempoRestanteSegundos()));
    }

    @Test
    void evaluarEstadoSesion_enProcesoVencido_caducaYDevuelveCierre() {
        Cuestionario c = enProcesoConBloque1Completo();
        c.setFechaPrimerIngreso(AHORA.minusMinutes(31));
        dadoCuestionario(c);

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertAll(
                () -> assertEquals(TipoEstadoSesion.CERRADO, dto.tipo()),
                () -> assertEquals(MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO, dto.cierre().motivo()));
        verify(c).caducar(AHORA);
        verify(cuestionarioDAO).actualizar(c);
    }

    @Test
    void evaluarEstadoSesion_enProcesoConAccesosAgotados_caducaYDevuelveAccesosAgotados() {
        Cuestionario c = enProcesoConBloque1Completo();
        c.setCantAccesos(3);
        dadoCuestionario(c);

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertEquals(MotivoCierre.ACCESOS_AGOTADOS, dto.cierre().motivo());
        verify(c).caducar(AHORA);
        verify(cuestionarioDAO).actualizar(c);
    }

    @Test
    void evaluarEstadoSesion_enProcesoVencidoYConAccesosAgotados_prevaleceElVencimiento() {
        Cuestionario c = enProcesoConBloque1Completo();
        c.setCantAccesos(3);
        c.setFechaPrimerIngreso(AHORA.minusMinutes(45));
        dadoCuestionario(c);

        EstadoSesionCuestionarioDTO dto = gestor.evaluarEstadoSesion(ID);

        assertEquals(MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO, dto.cierre().motivo());
    }

    @Test
    void evaluarEstadoSesion_enProcesoSinBloquesPendientes_lanzaEstadoInvalido() {
        dadoCuestionario(espia(cuestionario(EstadoCuestionario.EN_PROCESO, b1(true), b2(true))));

        EstadoCuestionarioInvalidoException ex = assertThrows(EstadoCuestionarioInvalidoException.class,
                () -> gestor.evaluarEstadoSesion(ID));

        assertEquals("El cuestionario no tiene bloques pendientes", ex.getMessage());
    }

    @Test
    void registrarExpiracion_enProceso_caducaYDevuelveTiempoEnProcesoVencido() {
        Cuestionario c = espia(EstadoCuestionario.EN_PROCESO);
        dadoCuestionario(c);

        CuestionarioCerradoDTO cierre = gestor.registrarExpiracion(ID);

        assertEquals(MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO, cierre.motivo());
        InOrder orden = inOrder(c, cuestionarioDAO);
        orden.verify(c).caducar(AHORA);
        orden.verify(cuestionarioDAO).actualizar(c);
    }

    @Test
    void reanudarCuestionario_enProcesoVigenteConAccesosDisponibles_reanudaPersisteYDevuelveBloque() {
        Cuestionario c = espia(EstadoCuestionario.EN_PROCESO);
        c.setCantAccesos(2);
        dadoCuestionario(c);

        BloquePreguntasDTO dto = gestor.reanudarCuestionario(ID);

        assertEquals(bloqueDto(1, 1, 1200L, 2, preguntasBloque1()), dto);
        InOrder orden = inOrder(c, cuestionarioDAO);
        orden.verify(c).reanudar(AHORA);
        orden.verify(cuestionarioDAO).actualizar(c);
    }

    @Test
    void reanudarCuestionario_conEstadosReales_incrementaLosAccesos() {
        Cuestionario real = estandar(EstadoCuestionario.EN_PROCESO);
        dadoCuestionario(real);

        BloquePreguntasDTO dto = gestor.reanudarCuestionario(ID);

        assertAll(
                () -> assertEquals(2, real.getCantAccesos()),
                () -> assertEquals(2, dto.accesoActual()));
        verify(cuestionarioDAO).actualizar(real);
    }

    @Test
    void reanudarCuestionario_accesosAgotados_caducaYLanzaCerradoSinReanudar() {
        Cuestionario c = espia(EstadoCuestionario.EN_PROCESO);
        c.setCantAccesos(3);
        dadoCuestionario(c);

        CuestionarioCerradoDTO cierre = assertLanzaCerrado(Op.REANUDAR);

        assertEquals(MotivoCierre.ACCESOS_AGOTADOS, cierre.motivo());
        verify(c).caducar(AHORA);
        verify(cuestionarioDAO).actualizar(c);
        verify(c, never()).reanudar(any());
    }

    static Stream<Arguments> operacionesConPlazoVencido() {
        return Stream.of(
                Arguments.of(Op.INICIAR, EstadoCuestionario.ACTIVO, MotivoCierre.TIEMPO_ACTIVO_VENCIDO),
                Arguments.of(Op.REANUDAR, EstadoCuestionario.EN_PROCESO, MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO),
                Arguments.of(Op.OBTENER, EstadoCuestionario.EN_PROCESO, MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO),
                Arguments.of(Op.GUARDAR, EstadoCuestionario.EN_PROCESO, MotivoCierre.TIEMPO_EN_PROCESO_VENCIDO));
    }

    @ParameterizedTest(name = "{0} con plazo vencido en {1}")
    @MethodSource("operacionesConPlazoVencido")
    void operacion_conPlazoVencido_caducaPersisteYLanzaCerrado(Op op, EstadoCuestionario estado,
            MotivoCierre esperado) {
        Cuestionario c = espia(estado);
        if (estado == EstadoCuestionario.ACTIVO) {
            c.setFechaCreacion(AHORA.minusMinutes(61));
        } else {
            c.setFechaPrimerIngreso(AHORA.minusMinutes(31));
        }
        dadoCuestionario(c);

        CuestionarioCerradoDTO cierre = assertLanzaCerrado(op);

        assertEquals(esperado, cierre.motivo());
        verify(c).caducar(AHORA);
        verify(cuestionarioDAO).actualizar(c);
        verificarSinTransiciones(c);
        verifyNoInteractions(respuestaDAO, calculador);
    }

    @Test
    void obtenerBloqueActual_enProcesoVigente_devuelveElBloquePendienteSinConsumirAcceso() {
        Cuestionario c = enProcesoConBloque1Completo();
        dadoCuestionario(c);

        BloquePreguntasDTO dto = gestor.obtenerBloqueActual(ID);

        assertEquals(bloqueDto(2, 3, 1200L, 1, preguntasBloque2()), dto);
        verify(c, never()).reanudar(any());
        verify(c, never()).incrementarAccesos();
        verify(cuestionarioDAO, never()).actualizar(any());
        assertEquals(1, c.getCantAccesos());
    }

    @Test
    void obtenerBloqueActual_sinBloquesPendientes_lanzaEstadoInvalido() {
        dadoCuestionario(espia(cuestionario(EstadoCuestionario.EN_PROCESO, b1(true), b2(true))));

        EstadoCuestionarioInvalidoException ex = assertThrows(EstadoCuestionarioInvalidoException.class,
                () -> gestor.obtenerBloqueActual(ID));

        assertEquals("El cuestionario no tiene bloques pendientes", ex.getMessage());
    }

    private static List<RespuestaDTO> respuestasBloque1() {
        return List.of(new RespuestaDTO(1L, 12L), new RespuestaDTO(2L, 21L));
    }

    @Test
    void guardarRespuestasBloque_nroDeBloqueDistintoDelPrimerPendiente_lanzaBloqueInvalido() {
        Cuestionario c = espia(EstadoCuestionario.EN_PROCESO);
        dadoCuestionario(c);

        BloqueInvalidoException ex = assertThrows(BloqueInvalidoException.class,
                () -> gestor.guardarRespuestasBloque(ID, 2, respuestasBloque1()));

        assertEquals("Debe responder el bloque 1 y se recibió el 2 (no hay retroceso ni saltos)", ex.getMessage());
        verify(c, never()).responder();
        verifyNoInteractions(respuestaDAO, calculador);
    }

    @Test
    void guardarRespuestasBloque_sinBloquesPendientes_lanzaEstadoInvalido() {
        dadoCuestionario(espia(cuestionario(EstadoCuestionario.EN_PROCESO, b1(true), b2(true))));

        EstadoCuestionarioInvalidoException ex = assertThrows(EstadoCuestionarioInvalidoException.class,
                () -> gestor.guardarRespuestasBloque(ID, 1, respuestasBloque1()));

        assertEquals("El cuestionario no tiene bloques pendientes", ex.getMessage());
        verifyNoInteractions(respuestaDAO, calculador);
    }

    @Test
    void guardarRespuestasBloque_cuestionarioSinBloques_lanzaEstadoInvalido() {
        dadoCuestionario(espia(cuestionario(EstadoCuestionario.EN_PROCESO)));

        assertThrows(EstadoCuestionarioInvalidoException.class,
                () -> gestor.guardarRespuestasBloque(ID, 1, respuestasBloque1()));
    }

    static Stream<Arguments> respuestasInvalidas() {
        return Stream.of(
                Arguments.of("lista nula", null, "El bloque 1 no tiene respuestas"),
                Arguments.of("lista vacía", List.<RespuestaDTO>of(), "El bloque 1 no tiene respuestas"),
                Arguments.of("respuesta nula", Collections.singletonList((RespuestaDTO) null),
                        "Hay una respuesta sin pregunta u opción"),
                Arguments.of("pregunta nula", List.of(new RespuestaDTO(null, 11L)),
                        "Hay una respuesta sin pregunta u opción"),
                Arguments.of("opción nula", List.of(new RespuestaDTO(1L, null)),
                        "Hay una respuesta sin pregunta u opción"),
                Arguments.of("pregunta duplicada", List.of(new RespuestaDTO(1L, 11L), new RespuestaDTO(1L, 12L)),
                        "La pregunta 1 está respondida más de una vez"),
                Arguments.of("menos respuestas que preguntas", List.of(new RespuestaDTO(1L, 11L)),
                        "Se esperaban 2 respuestas para el bloque 1 y se recibieron 1"),
                Arguments.of("más respuestas que preguntas",
                        List.of(new RespuestaDTO(1L, 11L), new RespuestaDTO(2L, 21L), new RespuestaDTO(3L, 31L)),
                        "Se esperaban 2 respuestas para el bloque 1 y se recibieron 3"),
                Arguments.of("falta una pregunta del bloque",
                        List.of(new RespuestaDTO(1L, 11L), new RespuestaDTO(99L, 11L)),
                        "Falta la respuesta a la pregunta 2"),
                Arguments.of("opción de otra pregunta", List.of(new RespuestaDTO(1L, 11L), new RespuestaDTO(2L, 999L)),
                        "La opción 999 no pertenece a la pregunta 2"));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("respuestasInvalidas")
    void guardarRespuestasBloque_respuestasInvalidas_lanzaBloqueInvalidoSinPersistir(String caso,
            List<RespuestaDTO> respuestas, String mensaje) {
        Cuestionario c = espia(EstadoCuestionario.EN_PROCESO);
        dadoCuestionario(c);

        BloqueInvalidoException ex = assertThrows(BloqueInvalidoException.class,
                () -> gestor.guardarRespuestasBloque(ID, 1, respuestas));

        assertEquals(mensaje, ex.getMessage());
        verify(c, never()).responder();
        verify(cuestionarioDAO, never()).actualizar(any());
        verifyNoInteractions(respuestaDAO, calculador);
    }

    @Test
    void guardarRespuestasBloque_bloqueIntermedio_guardaMarcaCompletadoYDevuelveElSiguiente() {
        Cuestionario c = espia(cuestionario(EstadoCuestionario.EN_PROCESO, b2(false), b1(false)));
        dadoCuestionario(c);
        List<RespuestaDTO> enviadas = List.of(new RespuestaDTO(2L, 21L), new RespuestaDTO(1L, 12L));

        ResultadoEnvioBloqueDTO resultado = gestor.guardarRespuestasBloque(ID, 1, enviadas);

        verify(respuestaDAO).insertarLote(respuestasGuardadas.capture());
        List<Respuesta> guardadas = List.copyOf(respuestasGuardadas.getValue());
        BloquePreguntas bloque1 = c.getBloques().stream().filter(b -> b.getNumeroBloque() == 1).findFirst().orElseThrow();
        assertAll(
                () -> assertFalse(resultado.finalizado()),
                () -> assertNull(resultado.resumenFinalizacion()),
                () -> assertEquals(bloqueDto(2, 3, 1200L, 1, preguntasBloque2()), resultado.siguienteBloque()),
                () -> assertTrue(bloque1.isCompletado()),
                () -> assertEquals(List.of(1L, 2L), guardadas.stream().map(r -> r.getPregunta().getId()).toList()),
                () -> assertEquals(List.of(12L, 21L), guardadas.stream().map(r -> r.getOpcionElegida().getId()).toList()),
                () -> assertTrue(guardadas.stream().allMatch(r -> AHORA.equals(r.getFechaHoraRespuesta()))),
                () -> assertTrue(guardadas.stream().allMatch(r -> r.getCuestionario() == c)),
                () -> assertEquals(2, c.getRespuestas().size()));
        InOrder orden = inOrder(c, respuestaDAO, cuestionarioDAO);
        orden.verify(c).responder();
        orden.verify(respuestaDAO).insertarLote(any());
        orden.verify(cuestionarioDAO).actualizar(c);
        verify(c, never()).finalizar(any());
        verifyNoInteractions(calculador);
    }

    @Test
    void guardarRespuestasBloque_ultimoBloque_finalizaCalculaResultadosYNoExponePuntajes() {
        Cuestionario c = espia(cuestionario(EstadoCuestionario.EN_PROCESO, b1(true), b2(false)));
        dadoCuestionario(c);
        List<RespuestaDTO> enviadas = List.of(new RespuestaDTO(3L, 31L), new RespuestaDTO(4L, 42L));

        ResultadoEnvioBloqueDTO resultado = gestor.guardarRespuestasBloque(ID, 2, enviadas);

        assertAll(
                () -> assertTrue(resultado.finalizado()),
                () -> assertNull(resultado.siguienteBloque()),
                () -> assertEquals(new CuestionarioFinalizadoDTO(ID, "Ana Pérez", "Dev", "Acme", "DNI", "123", null,
                        1, 3, 0L, 4, 2), resultado.resumenFinalizacion()),
                () -> assertTrue(Arrays.stream(CuestionarioFinalizadoDTO.class.getRecordComponents())
                        .noneMatch(rc -> rc.getName().toLowerCase().contains("puntaje"))));
        InOrder orden = inOrder(c, respuestaDAO, calculador, cuestionarioDAO);
        orden.verify(c).responder();
        orden.verify(respuestaDAO).insertarLote(any());
        orden.verify(c).finalizar(AHORA);
        orden.verify(calculador).calcularResultados(c);
        orden.verify(cuestionarioDAO).actualizar(c);
    }

    @Test
    void guardarRespuestasBloque_ultimoBloqueSinCambiarElEstadoDelBloque_cuentaTodasLasPreguntasContestadas() {
        Cuestionario c = espia(cuestionario(EstadoCuestionario.EN_PROCESO, b1(true), b2(false)));
        dadoCuestionario(c);

        ResultadoEnvioBloqueDTO resultado = gestor.guardarRespuestasBloque(ID, 2,
                List.of(new RespuestaDTO(4L, 41L), new RespuestaDTO(3L, 32L)));

        assertEquals(4, resultado.resumenFinalizacion().preguntasContestadas());
        assertTrue(c.getBloques().stream().allMatch(BloquePreguntas::isCompletado));
    }
}
