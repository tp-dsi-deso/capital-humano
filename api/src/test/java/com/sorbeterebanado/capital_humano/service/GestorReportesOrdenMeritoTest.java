package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.domain.Competencia;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.Empresa;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.domain.Evaluacion;
import com.sorbeterebanado.capital_humano.domain.Puesto;
import com.sorbeterebanado.capital_humano.domain.ResultadoCompetencia;
import com.sorbeterebanado.capital_humano.dto.CandidatoNoAptoDTO;
import com.sorbeterebanado.capital_humano.dto.DetalleCandidatoEvaluacionesDTO;
import com.sorbeterebanado.capital_humano.dto.EvaluacionResumenDTO;
import com.sorbeterebanado.capital_humano.dto.OrdenMeritoDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoOrdenMeritoDTO;
import com.sorbeterebanado.capital_humano.exception.RecursoNoEncontradoException;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.exportacion.DocumentoExportado;
import com.sorbeterebanado.capital_humano.exportacion.FactoriaExportador;
import com.sorbeterebanado.capital_humano.exportacion.FormatoExportacion;
import com.sorbeterebanado.capital_humano.exportacion.IExportadorFormato;
import com.sorbeterebanado.capital_humano.repository.dao.CuestionarioDAO;
import com.sorbeterebanado.capital_humano.repository.dao.EvaluacionDAO;
import com.sorbeterebanado.capital_humano.repository.dao.PuestoDAO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GestorReportesOrdenMeritoTest {

    @Mock
    private PuestoDAO puestoDAO;
    @Mock
    private EvaluacionDAO evaluacionDAO;
    @Mock
    private CuestionarioDAO cuestionarioDAO;
    @Mock
    private FactoriaExportador factoriaExportador;

    @InjectMocks
    private GestorReportesOrdenMerito gestor;

    private Puesto puesto;
    private Competencia comp1;
    private Competencia comp2;
    private Evaluacion ev1;

    @BeforeEach
    void setUp() {
        Empresa empresa = Empresa.builder().id(1L).nombre("Acme").build();
        puesto = Puesto.builder().id(1L).nombre("Desarrollador").empresa(empresa).build();
        comp1 = Competencia.builder().id(10L).nombre("Liderazgo").build();
        comp2 = Competencia.builder().id(20L).nombre("Comunicación").build();
        puesto.agregarCompetencia(comp1, 7);
        puesto.agregarCompetencia(comp2, 6);
        ev1 = evaluacion(1L);
    }

    // ---------------------------------------------------------------- búsqueda

    @Test
    void buscarPuestos_calculaCandidatosYEvaluaciones() {
        Evaluacion ev2 = evaluacion(2L);
        Candidato ana = candidato(1L, "Perez", "Ana");
        Candidato beto = candidato(2L, "Gomez", "Beto");
        cuestionario(11L, ana, ev1, EstadoCuestionario.COMPLETO);
        cuestionario(12L, beto, ev1, EstadoCuestionario.COMPLETO);
        cuestionario(13L, ana, ev2, EstadoCuestionario.COMPLETO);
        cuestionario(14L, beto, ev2, EstadoCuestionario.EN_PROCESO);

        when(puestoDAO.buscarPuestos(isNull(), eq(""), eq("acme"))).thenReturn(Set.of(puesto));
        when(evaluacionDAO.buscarPorPuesto(1L)).thenReturn(Set.of(ev1, ev2));

        List<PuestoOrdenMeritoDTO> resultado = gestor.buscarPuestos(null, null, " acme ");

        assertThat(resultado).hasSize(1);
        PuestoOrdenMeritoDTO dto = resultado.get(0);
        assertThat(dto.codigo()).isEqualTo(1L);
        assertThat(dto.empresa()).isEqualTo("Acme");
        assertThat(dto.cantidadCandidatos()).isEqualTo(2);
        assertThat(dto.cantidadEvaluaciones()).isEqualTo(2);
        assertThat(dto.cantidadEvaluacionesCompletas()).isEqualTo(1);
    }

    @Test
    void buscarPuestos_puestoSinEvaluaciones_devuelveCeros() {
        when(puestoDAO.buscarPuestos(eq(1L), eq("dev"), eq(""))).thenReturn(Set.of(puesto));
        when(evaluacionDAO.buscarPorPuesto(1L)).thenReturn(Set.of());

        PuestoOrdenMeritoDTO dto = gestor.buscarPuestos(1L, "dev", null).get(0);

        assertThat(dto.cantidadCandidatos()).isZero();
        assertThat(dto.cantidadEvaluaciones()).isZero();
        assertThat(dto.cantidadEvaluacionesCompletas()).isZero();
    }

    // ------------------------------------------------------ evaluaciones del puesto

    @Test
    void obtenerEvaluacionesDisponibles_devuelveResumenesConConteos() {
        cuestionario(11L, candidato(1L, "Perez", "Ana"), ev1, EstadoCuestionario.COMPLETO);
        cuestionario(12L, candidato(2L, "Gomez", "Beto"), ev1, EstadoCuestionario.ACTIVO);
        when(puestoDAO.buscarPorId(1L)).thenReturn(puesto);
        when(evaluacionDAO.buscarPorPuesto(1L)).thenReturn(Set.of(ev1));

        List<EvaluacionResumenDTO> resultado = gestor.obtenerEvaluacionesDisponibles(1L);

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).codigo()).isEqualTo(1L);
        assertThat(resultado.get(0).descripcion()).isEqualTo("Evaluación #1");
        assertThat(resultado.get(0).cantidadCandidatos()).isEqualTo(2);
        assertThat(resultado.get(0).cantidadCompletos()).isEqualTo(1);
    }

    @Test
    void obtenerEvaluacionesDisponibles_puestoSinEvaluaciones_devuelveListaVacia() {
        when(puestoDAO.buscarPorId(1L)).thenReturn(puesto);
        when(evaluacionDAO.buscarPorPuesto(1L)).thenReturn(Set.of());

        assertThat(gestor.obtenerEvaluacionesDisponibles(1L)).isEmpty();
    }

    @Test
    void obtenerEvaluacionesDisponibles_puestoInexistente_lanzaNoEncontrado() {
        when(puestoDAO.buscarPorId(99L)).thenReturn(null);

        assertThatThrownBy(() -> gestor.obtenerEvaluacionesDisponibles(99L))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    // --------------------------------------------------------------- orden de mérito

    @Test
    void generarOrdenMerito_sinEvaluaciones_lanzaValidacion() {
        assertThatThrownBy(() -> gestor.generarOrdenMerito(1L, List.of(), "JPEREZ"))
                .isInstanceOf(ValidacionNegocioException.class);
        assertThatThrownBy(() -> gestor.generarOrdenMerito(1L, null, "JPEREZ"))
                .isInstanceOf(ValidacionNegocioException.class);
    }

    @Test
    void generarOrdenMerito_evaluacionAjenaAlPuesto_lanzaValidacion() {
        when(puestoDAO.buscarPorId(1L)).thenReturn(puesto);
        when(evaluacionDAO.buscarPorPuesto(1L)).thenReturn(Set.of(ev1));

        assertThatThrownBy(() -> gestor.generarOrdenMerito(1L, List.of(1L, 7L), "JPEREZ"))
                .isInstanceOf(ValidacionNegocioException.class)
                .satisfies(ex -> assertThat(((ValidacionNegocioException) ex).getErrores())
                        .containsExactly("Evaluación #7"));
    }

    @Test
    void generarOrdenMerito_puestoInexistente_lanzaNoEncontrado() {
        when(puestoDAO.buscarPorId(99L)).thenReturn(null);

        assertThatThrownBy(() -> gestor.generarOrdenMerito(99L, List.of(1L), "JPEREZ"))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void generarOrdenMerito_clasificaYOrdenaAptosYNoAptos() {
        Cuestionario ana = cuestionario(11L, candidato(1L, "Perez", "Ana"), ev1, EstadoCuestionario.COMPLETO);
        Cuestionario beto = cuestionario(12L, candidato(2L, "Gomez", "Beto"), ev1, EstadoCuestionario.COMPLETO);
        Cuestionario carla = cuestionario(13L, candidato(3L, "Diaz", "Carla"), ev1, EstadoCuestionario.COMPLETO);
        Cuestionario dani = cuestionario(14L, candidato(4L, "Lopez", "Dani"), ev1, EstadoCuestionario.COMPLETO);
        cuestionario(15L, candidato(5L, "Ruiz", "Eva"), ev1, EstadoCuestionario.EN_PROCESO);
        resultado(ana, comp1, "9");
        resultado(ana, comp2, "8");
        resultado(beto, comp1, "8");
        resultado(beto, comp2, "6");
        resultado(carla, comp1, "5");
        resultado(carla, comp2, "9");
        resultado(dani, comp1, "3");
        resultado(dani, comp2, "2");

        stubOrden(Set.of(1L), ev1);

        OrdenMeritoDTO orden = gestor.generarOrdenMerito(1L, List.of(1L), "JPEREZ");

        assertThat(orden.puestoNombre()).isEqualTo("Desarrollador");
        assertThat(orden.empresaNombre()).isEqualTo("Acme");
        assertThat(orden.consultorEmisor()).isEqualTo("JPEREZ");
        assertThat(orden.evaluacionesConsideradas()).isEqualTo("Evaluación #1");
        assertThat(orden.totalAptos()).isEqualTo(2);
        assertThat(orden.totalNoAptos()).isEqualTo(3);

        assertThat(orden.candidatosAptos()).extracting("apellido").containsExactly("Perez", "Gomez");
        assertThat(orden.candidatosAptos().get(0).puntajeTotal()).isEqualByComparingTo("8.50");
        assertThat(orden.candidatosAptos().get(1).puntajeTotal()).isEqualByComparingTo("7.00");

        List<CandidatoNoAptoDTO> noAptos = orden.candidatosNoAptos();
        assertThat(noAptos).extracting("apellido").containsExactly("Diaz", "Lopez", "Ruiz");
        assertThat(noAptos.get(0).puntajeTotal()).isEqualByComparingTo("7.00");
        assertThat(noAptos.get(0).motivo()).contains("Liderazgo").doesNotContain("Comunicación");
        assertThat(noAptos.get(1).motivo()).contains("Liderazgo").contains("Comunicación");
        assertThat(noAptos.get(2).puntajeTotal()).isNull();
        assertThat(noAptos.get(2).motivo()).isEqualTo("No completó las evaluaciones: E1");
        assertThat(noAptos.get(2).tieneCuestionariosCompletos()).isFalse();
    }

    @Test
    void generarOrdenMerito_variasEvaluaciones_promediaYExigeTodasCompletas() {
        Evaluacion ev2 = evaluacion(2L);
        Cuestionario ana1 = cuestionario(11L, candidato(1L, "Perez", "Ana"), ev1, EstadoCuestionario.COMPLETO);
        Cuestionario ana2 = cuestionario(12L, ana1.getCandidato(), ev2, EstadoCuestionario.COMPLETO);
        Cuestionario beto1 = cuestionario(13L, candidato(2L, "Gomez", "Beto"), ev1, EstadoCuestionario.COMPLETO);
        resultado(ana1, comp1, "6");
        resultado(ana2, comp1, "10");
        resultado(ana1, comp2, "7");
        resultado(ana2, comp2, "7");
        resultado(beto1, comp1, "10");
        resultado(beto1, comp2, "10");

        stubOrden(Set.of(1L, 2L), ev1, ev2);

        OrdenMeritoDTO orden = gestor.generarOrdenMerito(1L, List.of(2L, 1L), "JPEREZ");

        assertThat(orden.evaluacionesConsideradas()).isEqualTo("Evaluación #1, Evaluación #2");
        assertThat(orden.candidatosAptos()).hasSize(1);
        assertThat(orden.candidatosAptos().get(0).apellido()).isEqualTo("Perez");
        assertThat(orden.candidatosAptos().get(0).puntajeTotal()).isEqualByComparingTo("7.50");
        assertThat(orden.candidatosNoAptos()).hasSize(1);
        CandidatoNoAptoDTO incompleto = orden.candidatosNoAptos().get(0);
        assertThat(incompleto.motivo()).isEqualTo("No completó las evaluaciones: E2");
        assertThat(incompleto.puntajeTotal()).isNull();
        assertThat(incompleto.tieneCuestionariosCompletos()).isTrue();
    }

    @Test
    void generarOrdenMerito_sinCuestionarios_devuelveListasVacias() {
        stubOrden(Set.of(1L), ev1);

        OrdenMeritoDTO orden = gestor.generarOrdenMerito(1L, List.of(1L), "JPEREZ");

        assertThat(orden.candidatosAptos()).isEmpty();
        assertThat(orden.candidatosNoAptos()).isEmpty();
        assertThat(orden.totalAptos()).isZero();
        assertThat(orden.totalNoAptos()).isZero();
    }

    @Test
    void generarOrdenMerito_competenciaSinResultado_cuentaComoCero() {
        Cuestionario ana = cuestionario(11L, candidato(1L, "Perez", "Ana"), ev1, EstadoCuestionario.COMPLETO);
        resultado(ana, comp1, "9");

        stubOrden(Set.of(1L), ev1);

        OrdenMeritoDTO orden = gestor.generarOrdenMerito(1L, List.of(1L), "JPEREZ");

        assertThat(orden.candidatosAptos()).isEmpty();
        assertThat(orden.candidatosNoAptos().get(0).motivo()).contains("Comunicación");
    }

    @Test
    void generarOrdenMerito_puestoSinRequisitos_usaElPuntajeDelCuestionario() {
        puesto.getCompetencias().clear();
        Cuestionario ana = cuestionario(11L, candidato(1L, "Perez", "Ana"), ev1, EstadoCuestionario.COMPLETO);
        ana.setPuntajeObtenido(new BigDecimal("6.75"));

        stubOrden(Set.of(1L), ev1);

        OrdenMeritoDTO orden = gestor.generarOrdenMerito(1L, List.of(1L), "JPEREZ");

        assertThat(orden.candidatosAptos()).hasSize(1);
        assertThat(orden.candidatosAptos().get(0).puntajeTotal()).isEqualByComparingTo("6.75");
    }

    // ------------------------------------------------------------------- exportación

    @Test
    void exportarOrdenMerito_sinFormato_lanzaValidacion() {
        assertThatThrownBy(() -> gestor.exportarOrdenMerito(1L, List.of(1L), null, "JPEREZ"))
                .isInstanceOf(ValidacionNegocioException.class);
    }

    @Test
    void exportarOrdenMerito_generaElDocumentoConUnaFilaPorCandidato() {
        Cuestionario ana = cuestionario(11L, candidato(1L, "Perez", "Ana"), ev1, EstadoCuestionario.COMPLETO);
        cuestionario(12L, candidato(2L, "Ruiz", "Eva"), ev1, EstadoCuestionario.EN_PROCESO);
        resultado(ana, comp1, "9");
        resultado(ana, comp2, "8");
        stubOrden(Set.of(1L), ev1);

        IExportadorFormato exportador = org.mockito.Mockito.mock(IExportadorFormato.class);
        when(factoriaExportador.obtenerExportador(FormatoExportacion.PDF)).thenReturn(exportador);
        when(exportador.getFormato()).thenReturn(FormatoExportacion.PDF);
        when(exportador.exportarDocumento(any(), any(), any(), any())).thenReturn(new byte[] { 1, 2, 3 });

        DocumentoExportado documento = gestor.exportarOrdenMerito(1L, List.of(1L), FormatoExportacion.PDF,
                "JPEREZ");

        assertThat(documento.formato()).isEqualTo(FormatoExportacion.PDF);
        assertThat(documento.nombreArchivo()).endsWith(".pdf");
        assertThat(documento.contenido()).containsExactly(1, 2, 3);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<List<String>>> filas = ArgumentCaptor.forClass(List.class);
        ArgumentCaptor<String> titulo = ArgumentCaptor.forClass(String.class);
        verify(exportador).exportarDocumento(titulo.capture(), any(), any(), filas.capture());
        assertThat(titulo.getValue()).contains("Orden de mérito").contains("Desarrollador");
        assertThat(filas.getValue()).hasSize(2);
    }

    // ----------------------------------------------------------- detalle de candidato

    @Test
    void obtenerDetalleCandidato_devuelveDesglosePorEvaluacion() {
        Cuestionario c = cuestionario(11L, candidato(1L, "Perez", "Ana"), ev1, EstadoCuestionario.COMPLETO);
        c.setPuntajeObtenido(new BigDecimal("8.50"));
        c.setCantAccesos(2);
        resultado(c, comp1, "9");
        resultado(c, comp2, "8");

        when(cuestionarioDAO.buscarPorCandidatoYEvaluaciones(eq(1L), eq(Set.of(1L)))).thenReturn(Set.of(c));
        when(puestoDAO.buscarPorId(1L)).thenReturn(puesto);

        DetalleCandidatoEvaluacionesDTO detalle = gestor.obtenerDetalleCandidato(1L, List.of(1L));

        assertThat(detalle.nroCandidato()).isEqualTo(1L);
        assertThat(detalle.nombreCompleto()).isEqualTo("Perez, Ana");
        assertThat(detalle.puntajeTotal()).isEqualByComparingTo("8.50");
        assertThat(detalle.evaluaciones()).hasSize(1);
        assertThat(detalle.evaluaciones().get(0).estadoCuestionario()).isEqualTo("COMPLETO");
        assertThat(detalle.evaluaciones().get(0).cantidadAccesos()).isEqualTo(2);
        assertThat(detalle.evaluaciones().get(0).nombreEvaluacion()).isEqualTo("Evaluación #1");
    }

    @Test
    void obtenerDetalleCandidato_cuestionarioIncompleto_noTienePuntaje() {
        Cuestionario c = cuestionario(11L, candidato(1L, "Perez", "Ana"), ev1, EstadoCuestionario.INCOMPLETO);

        when(cuestionarioDAO.buscarPorCandidatoYEvaluaciones(eq(1L), eq(Set.of(1L)))).thenReturn(Set.of(c));
        when(puestoDAO.buscarPorId(1L)).thenReturn(puesto);

        DetalleCandidatoEvaluacionesDTO detalle = gestor.obtenerDetalleCandidato(1L, List.of(1L));

        assertThat(detalle.puntajeTotal()).isNull();
        assertThat(detalle.evaluaciones().get(0).estadoCuestionario()).isEqualTo("INCOMPLETO");
    }

    @Test
    void obtenerDetalleCandidato_sinCuestionarios_lanzaNoEncontrado() {
        when(cuestionarioDAO.buscarPorCandidatoYEvaluaciones(eq(5L), eq(Set.of(1L)))).thenReturn(Set.of());

        assertThatThrownBy(() -> gestor.obtenerDetalleCandidato(5L, List.of(1L)))
                .isInstanceOf(RecursoNoEncontradoException.class);
    }

    @Test
    void obtenerDetalleCandidato_sinEvaluaciones_lanzaValidacion() {
        assertThatThrownBy(() -> gestor.obtenerDetalleCandidato(1L, List.of()))
                .isInstanceOf(ValidacionNegocioException.class);
    }

    // --------------------------------------------------------------------- helpers

    /** Configura los DAOs para generar el orden de mérito de las evaluaciones indicadas. */
    private void stubOrden(Set<Long> seleccionadas, Evaluacion... evaluaciones) {
        Set<Cuestionario> cuestionarios = new LinkedHashSet<>();
        for (Evaluacion evaluacion : evaluaciones) {
            cuestionarios.addAll(evaluacion.getCuestionarios());
        }
        when(puestoDAO.buscarPorId(1L)).thenReturn(puesto);
        when(evaluacionDAO.buscarPorPuesto(1L)).thenReturn(new LinkedHashSet<>(List.of(evaluaciones)));
        when(cuestionarioDAO.buscarPorEvaluaciones(eq(seleccionadas))).thenReturn(cuestionarios);
    }

    private Evaluacion evaluacion(Long id) {
        return Evaluacion.builder().id(id).puesto(puesto).build();
    }

    private Candidato candidato(Long id, String apellido, String nombre) {
        return Candidato.builder().nro(id).apellido(apellido).nombre(nombre)
                .tipoDoc("DNI").nroDoc("3000000" + id).build();
    }

    private Cuestionario cuestionario(Long id, Candidato candidato, Evaluacion evaluacion,
            EstadoCuestionario estado) {
        Cuestionario cuestionario = Cuestionario.builder().id(id).candidato(candidato).evaluacion(evaluacion)
                .estado(estado).claveIngreso("CLAVE" + id).build();
        evaluacion.getCuestionarios().add(cuestionario);
        return cuestionario;
    }

    private void resultado(Cuestionario cuestionario, Competencia competencia, String puntaje) {
        cuestionario.agregarResultadoCompetencia(ResultadoCompetencia.builder().competencia(competencia)
                .puntaje(new BigDecimal(puntaje)).build());
    }
}
