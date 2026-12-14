package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.AccionImportacion;
import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.repository.dao.CandidatoDAO;
import com.sorbeterebanado.capital_humano.service.ClasificadorCandidatos.Operacion;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.DatosFila;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.ErrorFila;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.LongStream;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClasificadorCandidatosTest {
    private static final LocalDate FECHA = LocalDate.of(1990, 5, 20);
    private static final String PREFIJO_CLAVE = "el candidato Nro 1 ya existe y no se pueden modificar: ";

    @Mock
    private CandidatoDAO candidatoDAO;
    @Captor
    private ArgumentCaptor<List<Long>> lotesExistentes;
    @Captor
    private ArgumentCaptor<List<Long>> lotesBloqueo;

    private ClasificadorCandidatos clasificador;
    private List<ErrorFila> errores;

    @BeforeEach
    void setUp() {
        clasificador = new ClasificadorCandidatos(candidatoDAO);
        errores = new ArrayList<>();
    }

    /** Constructor de {@link DatosFila} con valores por defecto coherentes con {@link #existente(long)}. */
    private static final class FilaB {
        int fila = 2;
        long nro = 1;
        String apellido = "Pérez";
        String nombre = "Ana";
        String tipoDoc = "DNI";
        String nroDoc = "12345678";
        LocalDate fecha = FECHA;
        String genero = "Femenino";
        String nacionalidad = "Argentina";
        String email = "ana@mail.com";
        String escolaridad = "Universitario";
        boolean eliminado = false;

        FilaB fila(int v) { fila = v; return this; }
        FilaB nro(long v) { nro = v; return this; }
        FilaB apellido(String v) { apellido = v; return this; }
        FilaB nombre(String v) { nombre = v; return this; }
        FilaB genero(String v) { genero = v; return this; }
        FilaB nacionalidad(String v) { nacionalidad = v; return this; }
        FilaB email(String v) { email = v; return this; }
        FilaB escolaridad(String v) { escolaridad = v; return this; }
        FilaB eliminado(boolean v) { eliminado = v; return this; }

        DatosFila build() {
            return new DatosFila(fila, nro, apellido, nombre, tipoDoc, nroDoc, fecha, genero, nacionalidad, email,
                    escolaridad, eliminado);
        }
    }

    private static FilaB fila() {
        return new FilaB();
    }

    private static Candidato existente(long nro) {
        return Candidato.builder().nro(nro).apellido("Pérez").nombre("Ana").tipoDoc("DNI").nroDoc("12345678")
                .fechaNacimiento(FECHA).genero("Femenino").nacionalidad("Argentina").email("ana@mail.com")
                .escolaridad("Universitario").eliminado(false).build();
    }

    private void dadoExistentes(Candidato... candidatos) {
        when(candidatoDAO.buscarPorNrosIncluyendoEliminados(any())).thenReturn(List.of(candidatos));
    }

    /**
     * Único punto que asume el tipo de retorno ({@code Set<Long>}) de
     * {@code buscarIdsConCuestionarioActivoOEnProceso}; si en tu DAO es otro, se ajusta solo acá.
     */
    private void dadoBloqueados(Long... nros) {
        when(candidatoDAO.buscarNrosConCuestionarioActivoOEnProceso(any())).thenReturn(Set.of(nros));
    }

    private static Consumer<Candidato> mut(Consumer<Candidato> mutador) {
        return mutador;
    }

    private static Consumer<FilaB> mutFila(Consumer<FilaB> mutador) {
        return mutador;
    }

    private List<Operacion> clasificarUna(DatosFila datos) {
        return clasificador.clasificar(List.of(datos), errores);
    }

    private void assertUnaOperacion(List<Operacion> ops, DatosFila datos, Candidato existente, AccionImportacion accion) {
        assertAll(
                () -> assertEquals(List.of(new Operacion(datos, existente, accion)), ops),
                () -> assertEquals(List.of(), errores));
    }

    @Test
    void clasificar_sinFilas_devuelveVacioYNoConsultaElDao() {
        List<Operacion> ops = clasificador.clasificar(List.of(), errores);

        assertAll(() -> assertTrue(ops.isEmpty()), () -> assertTrue(errores.isEmpty()));
        verifyNoInteractions(candidatoDAO);
    }

    @Test
    void clasificar_inexistenteNoEliminado_esCreado() {
        DatosFila datos = fila().eliminado(false).build();

        List<Operacion> ops = clasificarUna(datos);

        assertUnaOperacion(ops, datos, null, AccionImportacion.CREADO);
        verify(candidatoDAO).buscarPorNrosIncluyendoEliminados(List.of(1L));
        verifyNoMoreInteractions(candidatoDAO);
    }

    @Test
    void clasificar_inexistenteEliminado_esEliminadoSinConsultarBajas() {
        DatosFila datos = fila().eliminado(true).build();

        List<Operacion> ops = clasificarUna(datos);

        assertUnaOperacion(ops, datos, null, AccionImportacion.ELIMINADO);
        verify(candidatoDAO).buscarPorNrosIncluyendoEliminados(List.of(1L));
        verify(candidatoDAO, never()).buscarNrosConCuestionarioActivoOEnProceso(any());
        verifyNoMoreInteractions(candidatoDAO);
    }

    static Stream<Arguments> modificacionesDeCamposClave() {
        return Stream.of(
                Arguments.of(mut(c -> c.setTipoDoc("LE")), "tipo de documento"),
                Arguments.of(mut(c -> c.setTipoDoc(null)), "tipo de documento"),
                Arguments.of(mut(c -> c.setNroDoc("99999999")), "número de documento"),
                Arguments.of(mut(c -> c.setNroDoc(null)), "número de documento"),
                Arguments.of(mut(c -> c.setFechaNacimiento(LocalDate.of(1991, 1, 1))), "fecha de nacimiento"),
                Arguments.of(mut(c -> c.setFechaNacimiento(null)), "fecha de nacimiento"),
                Arguments.of(mut(c -> {
                    c.setTipoDoc("LE");
                    c.setNroDoc("1");
                    c.setFechaNacimiento(null);
                }), "tipo de documento, número de documento, fecha de nacimiento"));
    }

    @ParameterizedTest
    @MethodSource("modificacionesDeCamposClave")
    void clasificar_existenteConCampoClaveModificado_registraErrorYNoGeneraOperacion(
            Consumer<Candidato> mutador, String camposEsperados) {
        Candidato existente = existente(1);
        mutador.accept(existente);
        dadoExistentes(existente);

        List<Operacion> ops = clasificarUna(fila().fila(7).eliminado(true).build());

        assertAll(
                () -> assertTrue(ops.isEmpty()),
                () -> assertEquals(List.of(new ErrorFila(7, PREFIJO_CLAVE + camposEsperados)), errores));
        verify(candidatoDAO, never()).buscarNrosConCuestionarioActivoOEnProceso(any());
    }

    @Test
    void clasificar_tipoDocumentoIgualIgnorandoMayusculas_noEsModificacionDeClave() {
        Candidato existente = existente(1);
        existente.setTipoDoc("dni");
        dadoExistentes(existente);
        DatosFila datos = fila().build();

        List<Operacion> ops = clasificarUna(datos);

        assertUnaOperacion(ops, datos, existente, AccionImportacion.SIN_CAMBIOS);
    }

    @Test
    void clasificar_existenteSinNingunCambio_esSinCambios() {
        Candidato existente = existente(1);
        dadoExistentes(existente);
        DatosFila datos = fila().build();

        assertUnaOperacion(clasificarUna(datos), datos, existente, AccionImportacion.SIN_CAMBIOS);
    }

    static Stream<Arguments> cambiosEnCamposModificables() {
        return Stream.of(
                Arguments.of("apellido", mutFila(f -> f.apellido("Gómez"))),
                Arguments.of("nombre", mutFila(f -> f.nombre("Laura"))),
                Arguments.of("genero", mutFila(f -> f.genero("Masculino"))),
                Arguments.of("nacionalidad", mutFila(f -> f.nacionalidad("Chilena"))),
                Arguments.of("nacionalidad a null", mutFila(f -> f.nacionalidad(null))),
                Arguments.of("email", mutFila(f -> f.email("otro@mail.com"))),
                Arguments.of("email a null", mutFila(f -> f.email(null))),
                Arguments.of("escolaridad", mutFila(f -> f.escolaridad("Secundario"))),
                Arguments.of("escolaridad a null", mutFila(f -> f.escolaridad(null))));
    }

    @ParameterizedTest(name = "cambio en {0}")
    @MethodSource("cambiosEnCamposModificables")
    void clasificar_cambioEnCampoModificable_esActualizado(String campo, Consumer<FilaB> cambio) {
        Candidato existente = existente(1);
        dadoExistentes(existente);
        FilaB builder = fila();
        cambio.accept(builder);
        DatosFila datos = builder.build();

        assertUnaOperacion(clasificarUna(datos), datos, existente, AccionImportacion.ACTUALIZADO);
        verify(candidatoDAO, never()).buscarNrosConCuestionarioActivoOEnProceso(any());
    }

    @Test
    void clasificar_opcionalNullEnBaseYValorEnCsv_esActualizado() {
        Candidato existente = existente(1);
        existente.setNacionalidad(null);
        existente.setEmail(null);
        existente.setEscolaridad(null);
        dadoExistentes(existente);
        DatosFila datos = fila().build();

        assertUnaOperacion(clasificarUna(datos), datos, existente, AccionImportacion.ACTUALIZADO);
    }

    @Test
    void clasificar_opcionalesVacioOBlancoEnBaseYNullEnCsv_sonEquivalentesYNoHayCambios() {
        Candidato existente = existente(1);
        existente.setNacionalidad("");
        existente.setEmail("   ");
        existente.setEscolaridad(null);
        dadoExistentes(existente);
        DatosFila datos = fila().nacionalidad(null).email(null).escolaridad(null).build();

        assertUnaOperacion(clasificarUna(datos), datos, existente, AccionImportacion.SIN_CAMBIOS);
    }

    @Test
    void clasificar_existenteEliminadoYCsvNoEliminado_esActualizadoPorReactivacion() {
        Candidato existente = existente(1);
        existente.setEliminado(true);
        dadoExistentes(existente);
        DatosFila datos = fila().eliminado(false).build();

        assertUnaOperacion(clasificarUna(datos), datos, existente, AccionImportacion.ACTUALIZADO);
    }

    @Test
    void clasificar_existenteYaEliminadoYCsvEliminadoSinOtrosCambios_esSinCambiosYNoConsultaBajas() {
        Candidato existente = existente(1);
        existente.setEliminado(true);
        dadoExistentes(existente);
        DatosFila datos = fila().eliminado(true).build();

        assertUnaOperacion(clasificarUna(datos), datos, existente, AccionImportacion.SIN_CAMBIOS);
        verify(candidatoDAO, never()).buscarNrosConCuestionarioActivoOEnProceso(any());
    }

    @Test
    void clasificar_existenteActivoACsvEliminado_esEliminadoYConsultaCuestionariosEnCurso() {
        Candidato existente = existente(1);
        dadoExistentes(existente);
        DatosFila datos = fila().eliminado(true).build();

        List<Operacion> ops = clasificarUna(datos);

        assertUnaOperacion(ops, datos, existente, AccionImportacion.ELIMINADO);
        verify(candidatoDAO).buscarNrosConCuestionarioActivoOEnProceso(List.of(1L));
    }

    @Test
    void clasificar_bajaConCuestionarioEnCurso_registraError() {
        Candidato existente = existente(1);
        dadoExistentes(existente);
        dadoBloqueados(1L);

        clasificarUna(fila().fila(9).eliminado(true).build());

        assertEquals(List.of(new ErrorFila(9,
                "el candidato Nro 1 tiene un cuestionario en curso y no puede eliminarse")), errores);
    }

    @Test
    void clasificar_variasBajasConUnaSolaBloqueada_soloErrorEnLaBloqueada() {
        dadoExistentes(existente(1), existente(2));
        dadoBloqueados(2L);

        List<Operacion> ops = clasificador.clasificar(List.of(
                fila().fila(2).nro(1).eliminado(true).build(),
                fila().fila(3).nro(2).eliminado(true).build()), errores);

        assertAll(
                () -> assertEquals(2, ops.size()),
                () -> assertEquals(List.of(new ErrorFila(3,
                        "el candidato Nro 2 tiene un cuestionario en curso y no puede eliminarse")), errores));
        verify(candidatoDAO).buscarNrosConCuestionarioActivoOEnProceso(List.of(1L, 2L));
    }

    @Test
    void clasificar_bajaDeCandidatoNuevoConIdBloqueado_noSeConsultaNiGeneraError() {
        DatosFila datos = fila().eliminado(true).build();

        List<Operacion> ops = clasificarUna(datos);

        assertUnaOperacion(ops, datos, null, AccionImportacion.ELIMINADO);
        verify(candidatoDAO, never()).buscarNrosConCuestionarioActivoOEnProceso(any());
    }

    @Test
    void clasificar_mezclaDeFilas_conservaElOrdenDelArchivo() {
        Candidato sinCambios = existente(2);
        Candidato aActualizar = existente(3);
        dadoExistentes(sinCambios, aActualizar);
        DatosFila alta = fila().fila(2).nro(1).build();
        DatosFila igual = fila().fila(3).nro(2).build();
        DatosFila cambia = fila().fila(4).nro(3).apellido("Nuevo").build();

        List<Operacion> ops = clasificador.clasificar(List.of(alta, igual, cambia), errores);

        assertAll(
                () -> assertEquals(List.of(
                        new Operacion(alta, null, AccionImportacion.CREADO),
                        new Operacion(igual, sinCambios, AccionImportacion.SIN_CAMBIOS),
                        new Operacion(cambia, aActualizar, AccionImportacion.ACTUALIZADO)), ops),
                () -> assertTrue(errores.isEmpty()));
    }

    private void dadoExistentesTodosLosConsultados() {
        when(candidatoDAO.buscarPorNrosIncluyendoEliminados(any())).thenAnswer(inv -> {
            Collection<Long> nros = inv.getArgument(0);
            return nros.stream().map(ClasificadorCandidatosTest::existente).toList();
        });
    }

    private static List<DatosFila> filas(int cantidad, boolean eliminado) {
        return LongStream.rangeClosed(1, cantidad)
                .mapToObj(n -> fila().fila((int) n + 1).nro(n).eliminado(eliminado).build())
                .toList();
    }

    @Test
    void clasificar_exactamenteUnLote_consultaUnaSolaVez() {
        List<Operacion> ops = clasificador.clasificar(filas(1000, false), errores);

        assertEquals(1000, ops.size());
        verify(candidatoDAO, times(1)).buscarPorNrosIncluyendoEliminados(lotesExistentes.capture());
        assertEquals(1000, lotesExistentes.getValue().size());
        verify(candidatoDAO, never()).buscarNrosConCuestionarioActivoOEnProceso(any());
    }

    @Test
    void clasificar_masDeMilFilas_consultaExistentesYBloqueosEnLotesDe1000MasElResto() {
        dadoExistentesTodosLosConsultados();
        dadoBloqueados(1001L);

        List<Operacion> ops = clasificador.clasificar(filas(1001, true), errores);

        verify(candidatoDAO, times(2)).buscarPorNrosIncluyendoEliminados(lotesExistentes.capture());
        verify(candidatoDAO, times(2)).buscarNrosConCuestionarioActivoOEnProceso(lotesBloqueo.capture());
        assertAll(
                () -> assertEquals(1001, ops.size()),
                () -> assertTrue(ops.stream().allMatch(o -> o.accion() == AccionImportacion.ELIMINADO)),
                () -> assertEquals(List.of(1000, 1), lotesExistentes.getAllValues().stream().map(List::size).toList()),
                () -> assertEquals(List.of(1000, 1), lotesBloqueo.getAllValues().stream().map(List::size).toList()),
                () -> assertEquals(1L, lotesExistentes.getAllValues().get(0).get(0)),
                () -> assertEquals(1000L, lotesExistentes.getAllValues().get(0).get(999)),
                () -> assertEquals(List.of(1001L), lotesExistentes.getAllValues().get(1)),
                () -> assertEquals(List.of(1001L), lotesBloqueo.getAllValues().get(1)),
                () -> assertEquals(List.of(new ErrorFila(1002,
                        "el candidato Nro 1001 tiene un cuestionario en curso y no puede eliminarse")), errores));
    }
}
