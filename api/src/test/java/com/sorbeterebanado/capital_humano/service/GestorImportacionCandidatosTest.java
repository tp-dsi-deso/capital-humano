package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.AccionImportacion;
import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.dto.CandidatoImportadoResponseDTO;
import com.sorbeterebanado.capital_humano.dto.ResultadoImportacionResponseDTO;
import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.repository.dao.CandidatoDAO;
import com.sorbeterebanado.capital_humano.service.ClasificadorCandidatos.Operacion;
import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.Columna;
import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.ContenidoCsv;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.DatosFila;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.ErrorFila;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GestorImportacionCandidatosTest {
    private static final LocalDate FECHA = LocalDate.of(1990, 5, 20);
    private static final ContenidoCsv CSV = new ContenidoCsv(new EnumMap<>(Columna.class), 11, List.of());
    private static final List<DatosFila> FILAS = List.of(datos(2, 1, "Pérez", "Ana", false));
    private static final String MSG_ERRORES = "El archivo contiene errores en %d fila(s). No se importó ningún candidato.";

    @Mock
    private LectorCsvCandidatos lector;
    @Mock
    private ValidadorFilasCandidatos validador;
    @Mock
    private ClasificadorCandidatos clasificador;
    @Mock
    private CandidatoDAO candidatoDAO;
    @Mock
    private MultipartFile archivo;
    @Captor
    private ArgumentCaptor<Collection<Candidato>> guardados;
    @Captor
    private ArgumentCaptor<List<ErrorFila>> erroresAlValidador;
    @Captor
    private ArgumentCaptor<List<ErrorFila>> erroresAlClasificador;

    private GestorImportacionCandidatos gestor;

    @BeforeEach
    void setUp() {
        gestor = new GestorImportacionCandidatos(lector, validador, clasificador, candidatoDAO);
    }

    private static DatosFila datos(int fila, long nro, String apellido, String nombre, boolean eliminado) {
        return new DatosFila(fila, nro, apellido, nombre, "DNI", "DOC" + nro, FECHA, "Femenino", "Argentina",
                nro + "@mail.com", "Universitario", eliminado);
    }

    private static Candidato candidato(long nro, String apellido, String nombre, boolean eliminado) {
        return Candidato.builder().nro(nro).apellido(apellido).nombre(nombre).tipoDoc("DNI").nroDoc("DOC" + nro)
                .fechaNacimiento(FECHA).genero("Femenino").nacionalidad("Argentina").email(nro + "@mail.com")
                .escolaridad("Universitario").eliminado(eliminado).build();
    }

    private static CandidatoImportadoResponseDTO dto(Candidato c, AccionImportacion accion) {
        return new CandidatoImportadoResponseDTO(c.getNro(), c.getApellido(), c.getNombre(), c.getTipoDoc(),
                c.getNroDoc(), c.getEmail(), accion);
    }

    private void dadoLectura() {
        when(lector.leer(archivo)).thenReturn(CSV);
    }

    private void dadoLecturaYValidacion() {
        dadoLectura();
        when(validador.validarFilas(eq(CSV), anyList())).thenReturn(FILAS);
    }

    private void dadoOperaciones(List<Operacion> operaciones) {
        dadoLecturaYValidacion();
        when(clasificador.clasificar(eq(FILAS), anyList())).thenReturn(operaciones);
    }

    @Test
    void importar_mezclaDeAcciones_persisteSoloLoModificadoYDevuelveContadoresYDetalle() {
        // CREADO (nuevo nro 1)
        DatosFila dCreado = datos(2, 1, "Nueva", "Ana", false);
        // ACTUALIZADO (existente nro 2) con datos de clave distintos para comprobar que no se copian
        Candidato ex2 = Candidato.builder().nro(2L).apellido("Viejo").nombre("Viejo").tipoDoc("DNI").nroDoc("DOC2")
                .fechaNacimiento(FECHA).genero("Masculino").nacionalidad(null).email(null).escolaridad(null)
                .eliminado(false).build();
        DatosFila dActualizado = new DatosFila(3, 2L, "Nuevo", "Nombre2", "LE", "OTRO", LocalDate.of(2000, 1, 1),
                "Femenino", "Chilena", "2@mail.com", "Secundario", false);
        // ELIMINADO (existente nro 3)
        Candidato ex3 = candidato(3, "Gómez", "Luis", false);
        DatosFila dEliminado = datos(4, 3, "Gómez", "Luis", true);
        // SIN_CAMBIOS (existente nro 4)
        Candidato ex4 = candidato(4, "Ruiz", "Eva", false);
        DatosFila dSinCambios = datos(5, 4, "Ruiz", "Eva", false);
        // ELIMINADO (nuevo nro 5, ya viene eliminado)
        DatosFila dBajaNueva = datos(6, 5, "Baja", "Nuevo5", true);
        dadoOperaciones(List.of(
                new Operacion(dCreado, null, AccionImportacion.CREADO),
                new Operacion(dActualizado, ex2, AccionImportacion.ACTUALIZADO),
                new Operacion(dEliminado, ex3, AccionImportacion.ELIMINADO),
                new Operacion(dSinCambios, ex4, AccionImportacion.SIN_CAMBIOS),
                new Operacion(dBajaNueva, null, AccionImportacion.ELIMINADO)));

        ResultadoImportacionResponseDTO resultado = gestor.importar(archivo);

        verify(candidatoDAO).guardarImportacion(guardados.capture());
        List<Candidato> aGuardar = List.copyOf(guardados.getValue());
        Candidato creadoEsperado = candidato(1, "Nueva", "Ana", false);
        Candidato bajaNuevaEsperada = candidato(5, "Baja", "Nuevo5", true);
        Candidato ex3Esperado = candidato(3, "Gómez", "Luis", true);
        assertAll(
                () -> assertEquals(4, aGuardar.size()),
                () -> assertEquals(creadoEsperado, aGuardar.get(0)),
                () -> assertSame(ex2, aGuardar.get(1)),
                () -> assertSame(ex3, aGuardar.get(2)),
                () -> assertEquals(bajaNuevaEsperada, aGuardar.get(3)),
                () -> assertEquals("Nuevo", ex2.getApellido()),
                () -> assertEquals("Nombre2", ex2.getNombre()),
                () -> assertEquals("Femenino", ex2.getGenero()),
                () -> assertEquals("Chilena", ex2.getNacionalidad()),
                () -> assertEquals("2@mail.com", ex2.getEmail()),
                () -> assertEquals("Secundario", ex2.getEscolaridad()),
                () -> assertEquals("DNI", ex2.getTipoDoc()),
                () -> assertEquals("DOC2", ex2.getNroDoc()),
                () -> assertEquals(FECHA, ex2.getFechaNacimiento()),
                () -> assertEquals(ex3Esperado, ex3),
                () -> assertEquals(candidato(4, "Ruiz", "Eva", false), ex4),
                () -> assertEquals(new ResultadoImportacionResponseDTO(1, 1, 2, 1, List.of(
                        dto(creadoEsperado, AccionImportacion.CREADO),
                        dto(ex2, AccionImportacion.ACTUALIZADO),
                        dto(ex3Esperado, AccionImportacion.ELIMINADO),
                        dto(ex4, AccionImportacion.SIN_CAMBIOS),
                        dto(bajaNuevaEsperada, AccionImportacion.ELIMINADO))), resultado));
    }

    @Test
    void importar_pasaLaMismaListaDeErroresAValidadorYClasificadorYRespetaElOrdenDeLlamadas() {
        dadoOperaciones(List.of());

        gestor.importar(archivo);

        InOrder orden = inOrder(lector, validador, clasificador, candidatoDAO);
        orden.verify(lector).leer(archivo);
        orden.verify(validador).validarFilas(eq(CSV), erroresAlValidador.capture());
        orden.verify(clasificador).clasificar(eq(FILAS), erroresAlClasificador.capture());
        orden.verify(candidatoDAO).guardarImportacion(any());
        assertSame(erroresAlValidador.getValue(), erroresAlClasificador.getValue());
    }

    @Test
    void importar_soloSinCambios_guardaListaVaciaYContabilizaSinCambios() {
        Candidato ex = candidato(4, "Ruiz", "Eva", false);
        dadoOperaciones(List.of(new Operacion(datos(2, 4, "Ruiz", "Eva", false), ex, AccionImportacion.SIN_CAMBIOS)));

        ResultadoImportacionResponseDTO resultado = gestor.importar(archivo);

        verify(candidatoDAO).guardarImportacion(guardados.capture());
        assertAll(
                () -> assertEquals(List.of(), List.copyOf(guardados.getValue())),
                () -> assertEquals(new ResultadoImportacionResponseDTO(0, 0, 0, 1,
                        List.of(dto(ex, AccionImportacion.SIN_CAMBIOS))), resultado));
    }

    @Test
    void importar_sinOperaciones_devuelveContadoresEnCeroYDetalleVacio() {
        dadoOperaciones(List.of());

        ResultadoImportacionResponseDTO resultado = gestor.importar(archivo);

        assertEquals(new ResultadoImportacionResponseDTO(0, 0, 0, 0, List.of()), resultado);
    }

    @Test
    void importar_conErroresDeValidadorYClasificador_lanzaConMensajesOrdenadosPorFilaYNoPersiste() {
        dadoLectura();
        when(validador.validarFilas(eq(CSV), anyList())).thenAnswer(inv -> {
            List<ErrorFila> errores = inv.getArgument(1);
            errores.add(new ErrorFila(5, "b"));
            errores.add(new ErrorFila(3, "a"));
            return FILAS;
        });
        when(clasificador.clasificar(eq(FILAS), anyList())).thenAnswer(inv -> {
            List<ErrorFila> errores = inv.getArgument(1);
            errores.add(new ErrorFila(5, "c"));
            return List.of();
        });

        ValidacionNegocioException ex = assertThrows(ValidacionNegocioException.class, () -> gestor.importar(archivo));

        assertAll(
                () -> assertEquals(MSG_ERRORES.formatted(2), ex.getMessage()),
                () -> assertEquals(List.of("Fila 3: a", "Fila 5: b", "Fila 5: c"), ex.getErrores()));
        verifyNoInteractions(candidatoDAO);
    }

    @Test
    void importar_erroresSoloDelClasificadorConOperacionesValidas_noPersisteNada() {
        Candidato ex = candidato(1, "Pérez", "Ana", false);
        dadoLecturaYValidacion();
        when(clasificador.clasificar(eq(FILAS), anyList())).thenAnswer(inv -> {
            List<ErrorFila> errores = inv.getArgument(1);
            errores.add(new ErrorFila(2, "tiene un cuestionario en curso"));
            return List.of(new Operacion(FILAS.get(0), ex, AccionImportacion.ELIMINADO));
        });

        ValidacionNegocioException e = assertThrows(ValidacionNegocioException.class, () -> gestor.importar(archivo));

        assertAll(
                () -> assertEquals(MSG_ERRORES.formatted(1), e.getMessage()),
                () -> assertEquals(List.of("Fila 2: tiene un cuestionario en curso"), e.getErrores()),
                () -> assertEquals(false, ex.isEliminado()));
        verify(candidatoDAO, never()).guardarImportacion(any());
    }

    @Test
    void importar_variosErroresEnLaMismaFila_cuentaLaFilaUnaSolaVez() {
        dadoLectura();
        when(validador.validarFilas(eq(CSV), anyList())).thenAnswer(inv -> {
            List<ErrorFila> errores = inv.getArgument(1);
            errores.add(new ErrorFila(4, "x"));
            errores.add(new ErrorFila(4, "y"));
            errores.add(new ErrorFila(2, "z"));
            return FILAS;
        });
        when(clasificador.clasificar(eq(FILAS), anyList())).thenReturn(List.of());

        ValidacionNegocioException ex = assertThrows(ValidacionNegocioException.class, () -> gestor.importar(archivo));

        assertAll(
                () -> assertEquals(MSG_ERRORES.formatted(2), ex.getMessage()),
                () -> assertEquals(List.of("Fila 2: z", "Fila 4: x", "Fila 4: y"), ex.getErrores()));
    }

    @Test
    void importar_lectorLanzaValidacionNegocio_propagaSinLlamarAOtrosColaboradores() {
        ValidacionNegocioException original = new ValidacionNegocioException("El archivo seleccionado debe tener extensión .csv");
        when(lector.leer(archivo)).thenThrow(original);

        ValidacionNegocioException ex = assertThrows(ValidacionNegocioException.class, () -> gestor.importar(archivo));

        assertSame(original, ex);
        verifyNoInteractions(validador, clasificador, candidatoDAO);
    }
}
