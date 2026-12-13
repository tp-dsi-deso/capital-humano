package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.Columna;
import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.ContenidoCsv;
import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.FilaCsv;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.DatosFila;
import com.sorbeterebanado.capital_humano.service.ValidadorFilasCandidatos.ErrorFila;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ValidadorFilasCandidatosTest {
    private static final int TOTAL = Columna.values().length;
    private static final Map<Columna, Integer> INDICES = indicesNaturales();

    private ValidadorFilasCandidatos validador;
    private List<ErrorFila> errores;

    @BeforeEach
    void setUp() {
        validador = new ValidadorFilasCandidatos();
        errores = new ArrayList<>();
    }

    private static Map<Columna, Integer> indicesNaturales() {
        Map<Columna, Integer> indices = new EnumMap<>(Columna.class);
        for (Columna c : Columna.values()) {
            indices.put(c, c.ordinal());
        }
        return indices;
    }

    private static String[] celdasValidas() {
        String[] celdas = new String[TOTAL];
        celdas[Columna.NRO_CANDIDATO.ordinal()] = "1";
        celdas[Columna.APELLIDO.ordinal()] = "Pérez";
        celdas[Columna.NOMBRE.ordinal()] = "Ana";
        celdas[Columna.NRO_DOCUMENTO.ordinal()] = "12345678";
        celdas[Columna.TIPO_DOCUMENTO.ordinal()] = "DNI";
        celdas[Columna.FECHA_NACIMIENTO.ordinal()] = "1990-05-20";
        celdas[Columna.GENERO.ordinal()] = "H";
        celdas[Columna.NACIONALIDAD.ordinal()] = "Argentina";
        celdas[Columna.EMAIL.ordinal()] = "ana@mail.com";
        celdas[Columna.ESCOLARIDAD.ordinal()] = "Universitario";
        celdas[Columna.ELIMINADO.ordinal()] = "false";
        return celdas;
    }

    private static FilaCsv filaCon(int numero, Map<Columna, String> cambios) {
        String[] celdas = celdasValidas();
        cambios.forEach((columna, valor) -> celdas[columna.ordinal()] = valor);
        return new FilaCsv(numero, celdas);
    }

    private static FilaCsv filaCon(int numero, Columna columna, String valor) {
        return filaCon(numero, Map.of(columna, valor));
    }

    private static FilaCsv filaValida(int numero, long nroCandidato) {
        return filaCon(numero, Columna.NRO_CANDIDATO, String.valueOf(nroCandidato));
    }

    private List<DatosFila> validar(FilaCsv... filas) {
        return validador.validarFilas(new ContenidoCsv(INDICES, TOTAL, List.of(filas)), errores);
    }

    private List<String> motivos() {
        return errores.stream().map(ErrorFila::motivo).toList();
    }

    private DatosFila unicaValida(FilaCsv fila) {
        List<DatosFila> validas = validar(fila);
        assertAll(() -> assertEquals(List.of(), errores), () -> assertEquals(1, validas.size()));
        return validas.get(0);
    }

    @Test
    void validarFilas_filaValidaCompleta_devuelveDatosTipados() {
        DatosFila datos = unicaValida(filaValida(2, 1));

        assertEquals(new DatosFila(2, 1L, "Pérez", "Ana", "DNI", "12345678", LocalDate.of(1990, 5, 20),
                "Masculino", "Argentina", "ana@mail.com", "Universitario", false), datos);
    }

    @Test
    void validarFilas_sinFilas_devuelveListaVaciaSinErrores() {
        List<DatosFila> validas = validar();

        assertAll(() -> assertTrue(validas.isEmpty()), () -> assertTrue(errores.isEmpty()));
    }

    @Test
    void validarFilas_respetaIndicesDeColumnasEnOrdenDistinto() {
        Map<Columna, Integer> invertidos = new EnumMap<>(Columna.class);
        String[] original = celdasValidas();
        String[] invertidas = new String[TOTAL];
        for (Columna c : Columna.values()) {
            int pos = TOTAL - 1 - c.ordinal();
            invertidos.put(c, pos);
            invertidas[pos] = original[c.ordinal()];
        }
        ContenidoCsv csv = new ContenidoCsv(invertidos, TOTAL, List.of(new FilaCsv(7, invertidas)));

        List<DatosFila> validas = validador.validarFilas(csv, errores);

        assertAll(
                () -> assertEquals(List.of(), errores),
                () -> assertEquals(1, validas.size()),
                () -> assertEquals(1L, validas.get(0).nroCandidato()),
                () -> assertEquals("Pérez", validas.get(0).apellido()),
                () -> assertEquals(7, validas.get(0).fila()));
    }

    @Test
    void validarFilas_cantidadDeCeldasDistinta_registraErrorYContinuaConLasDemas() {
        List<DatosFila> validas = validar(
                new FilaCsv(2, new String[TOTAL - 1]),
                new FilaCsv(3, new String[TOTAL + 1]),
                filaValida(4, 4));

        assertAll(
                () -> assertEquals(List.of(
                        new ErrorFila(2, "cantidad de columnas incorrecta (se esperaban 11 y se encontraron 10)"),
                        new ErrorFila(3, "cantidad de columnas incorrecta (se esperaban 11 y se encontraron 12)")),
                        errores),
                () -> assertEquals(1, validas.size()),
                () -> assertEquals(4L, validas.get(0).nroCandidato()));
    }

    @Test
    void validarFilas_variosErroresEnLaMismaFila_losAcumulaTodos() {
        List<DatosFila> validas = validar(filaCon(2, Map.of(
                Columna.APELLIDO, "",
                Columna.NRO_CANDIDATO, "abc",
                Columna.TIPO_DOCUMENTO, "CI",
                Columna.FECHA_NACIMIENTO, "20/05/1990",
                Columna.GENERO, "X",
                Columna.ELIMINADO, "quizas")));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(6, errores.size()),
                () -> assertTrue(errores.stream().allMatch(e -> e.fila() == 2)),
                () -> assertEquals("el campo 'Apellido' es obligatorio", motivos().get(0)),
                () -> assertTrue(motivos().get(1).startsWith("Nro candidato 'abc' inválido")),
                () -> assertTrue(motivos().get(2).startsWith("tipo de documento 'CI' inválido")),
                () -> assertTrue(motivos().get(3).startsWith("fecha de nacimiento '20/05/1990' inválida")),
                () -> assertTrue(motivos().get(4).startsWith("género 'X' inválido")),
                () -> assertTrue(motivos().get(5).startsWith("valor 'quizas' inválido en 'Eliminado'")));
    }

    @Test
    void validarFilas_erroresEnVariasFilas_noAbortaEnElPrimero() {
        List<DatosFila> validas = validar(
                filaCon(2, Columna.GENERO, "X"),
                filaValida(3, 3),
                filaCon(4, Columna.ELIMINADO, "si"),
                new FilaCsv(5, new String[1]),
                filaValida(6, 6));

        assertAll(
                () -> assertEquals(List.of(3L, 6L), validas.stream().map(DatosFila::nroCandidato).toList()),
                () -> assertEquals(List.of(2, 4, 5), errores.stream().map(ErrorFila::fila).toList()));
    }

    @Test
    void validarFilas_nroCandidatoDuplicado_registraErrorConFilaOriginalYNoAgregaLaSegunda() {
        List<DatosFila> validas = validar(filaValida(2, 1), filaValida(3, 2), filaValida(4, 1), filaValida(5, 1));

        assertAll(
                () -> assertEquals(List.of(1L, 2L), validas.stream().map(DatosFila::nroCandidato).toList()),
                () -> assertEquals(List.of(
                        new ErrorFila(4, "el Nro candidato 1 está repetido en el archivo (ya figura en la fila 2)"),
                        new ErrorFila(5, "el Nro candidato 1 está repetido en el archivo (ya figura en la fila 2)")),
                        errores));
    }

    @Test
    void validarFilas_primeraOcurrenciaInvalida_laSegundaConMismoNroSeAcepta() {
        List<DatosFila> validas = validar(filaCon(2, Columna.GENERO, "X"), filaValida(3, 1));

        assertAll(
                () -> assertEquals(1, validas.size()),
                () -> assertEquals(3, validas.get(0).fila()),
                () -> assertEquals(1, errores.size()),
                () -> assertEquals(2, errores.get(0).fila()));
    }

    static Stream<Arguments> obligatoriasVacias() {
        return Arrays.stream(Columna.values())
                .filter(c -> c.obligatoria)
                .flatMap(c -> Stream.of(Arguments.of(c, ""), Arguments.of(c, "   ")));
    }

    @ParameterizedTest
    @MethodSource("obligatoriasVacias")
    void validarFilas_campoObligatorioVacioOEnBlanco_registraUnUnicoError(Columna columna, String valor) {
        List<DatosFila> validas = validar(filaCon(2, columna, valor));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(List.of(new ErrorFila(2, "el campo '" + columna.titulo + "' es obligatorio")),
                        errores));
    }

    @Test
    void validarFilas_opcionalesVaciosOEnBlanco_seMapeanANull() {
        DatosFila datos = unicaValida(filaCon(2, Map.of(
                Columna.NACIONALIDAD, "",
                Columna.EMAIL, "   ",
                Columna.ESCOLARIDAD, "\"\"")));

        assertAll(
                () -> assertNull(datos.nacionalidad()),
                () -> assertNull(datos.email()),
                () -> assertNull(datos.escolaridad()));
    }

    @Test
    void validarFilas_opcionalesConContenido_seRecortanYSeQuitanComillas() {
        DatosFila datos = unicaValida(filaCon(2, Map.of(
                Columna.NACIONALIDAD, "  Chilena  ",
                Columna.EMAIL, "\"x@y.com\"",
                Columna.ESCOLARIDAD, "  Secundario",
                Columna.APELLIDO, " \"Gómez\" ")));

        assertAll(
                () -> assertEquals("Chilena", datos.nacionalidad()),
                () -> assertEquals("x@y.com", datos.email()),
                () -> assertEquals("Secundario", datos.escolaridad()),
                () -> assertEquals("Gómez", datos.apellido()));
    }

    static Stream<Columna> columnasConLongitudSinTipoDocumento() {
        return Arrays.stream(Columna.values()).filter(c -> c.maxLongitud > 0 && c != Columna.TIPO_DOCUMENTO);
    }

    @ParameterizedTest
    @MethodSource("columnasConLongitudSinTipoDocumento")
    void validarFilas_valorJustoEnLaLongitudMaxima_esValido(Columna columna) {
        DatosFila datos = unicaValida(filaCon(2, columna, "a".repeat(columna.maxLongitud)));

        assertEquals(2, datos.fila());
    }

    @ParameterizedTest
    @MethodSource("columnasConLongitudSinTipoDocumento")
    void validarFilas_valorExcedeLongitudMaximaEnUno_registraError(Columna columna) {
        List<DatosFila> validas = validar(filaCon(2, columna, "a".repeat(columna.maxLongitud + 1)));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(List.of(new ErrorFila(2, "el campo '%s' debe tener %d caracteres o menos"
                        .formatted(columna.titulo, columna.maxLongitud))), errores));
    }

    @Test
    void validarFilas_tipoDocumentoExcedeLongitud_registraErrorDeLongitudYDeTipo() {
        String largo = "A".repeat(21);

        List<DatosFila> validas = validar(filaCon(2, Columna.TIPO_DOCUMENTO, largo));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(2, errores.size()),
                () -> assertEquals("el campo 'Tipo documento' debe tener 20 caracteres o menos", motivos().get(0)),
                () -> assertTrue(motivos().get(1).startsWith("tipo de documento '" + largo + "' inválido")));
    }

    @ParameterizedTest
    @CsvSource({"42,42", "9999999999,9999999999", "1,1"})
    void validarFilas_nroCandidatoPositivo_seConvierteALong(String texto, long esperado) {
        DatosFila datos = unicaValida(filaCon(2, Columna.NRO_CANDIDATO, texto));

        assertEquals(esperado, datos.nroCandidato());
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "0", "-5", "1.5", "99999999999999999999", "12a"})
    void validarFilas_nroCandidatoNoNumericoCeroONegativo_registraError(String valor) {
        List<DatosFila> validas = validar(filaCon(2, Columna.NRO_CANDIDATO, valor));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(List.of(new ErrorFila(2, "Nro candidato '%s' inválido: se esperaba un número entero positivo"
                        .formatted(valor))), errores));
    }

    @ParameterizedTest
    @CsvSource({"dni,DNI", "DNI,DNI", "le,LE", "LE,LE", "lc,LC", "Pp,PP"})
    void validarFilas_tipoDocumentoValido_seNormalizaAMayusculas(String entrada, String esperado) {
        DatosFila datos = unicaValida(filaCon(2, Columna.TIPO_DOCUMENTO, entrada));

        assertEquals(esperado, datos.tipoDocumento());
    }

    @ParameterizedTest
    @ValueSource(strings = {"CI", "DNI2", "pasaporte"})
    void validarFilas_tipoDocumentoInvalido_registraError(String valor) {
        List<DatosFila> validas = validar(filaCon(2, Columna.TIPO_DOCUMENTO, valor));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(List.of(new ErrorFila(2, "tipo de documento '%s' inválido: se esperaba DNI, LE, LC, PP"
                        .formatted(valor))), errores));
    }

    @ParameterizedTest
    @ValueSource(strings = {"20/05/1990", "texto", "2025-02-29", "1990-13-01", "1990-05-32"})
    void validarFilas_fechaConFormatoInvalidoOInexistente_registraError(String valor) {
        List<DatosFila> validas = validar(filaCon(2, Columna.FECHA_NACIMIENTO, valor));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(List.of(new ErrorFila(2,
                        "fecha de nacimiento '%s' inválida: se esperaba el formato aaaa-mm-dd".formatted(valor))),
                        errores));
    }

    @Test
    void validarFilas_fechaFutura_registraError() {
        String manana = LocalDate.now().plusDays(1).toString();

        List<DatosFila> validas = validar(filaCon(2, Columna.FECHA_NACIMIENTO, manana));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(List.of(new ErrorFila(2,
                        "fecha de nacimiento '%s' inválida: no puede ser una fecha futura".formatted(manana))), errores));
    }

    @Test
    void validarFilas_fechaDeHoyOPasada_esValida() {
        LocalDate hoy = LocalDate.now();
        LocalDate ayer = hoy.minusDays(1);

        List<DatosFila> validas = validar(
                filaCon(2, Map.of(Columna.NRO_CANDIDATO, "1", Columna.FECHA_NACIMIENTO, hoy.toString())),
                filaCon(3, Map.of(Columna.NRO_CANDIDATO, "2", Columna.FECHA_NACIMIENTO, ayer.toString())),
                filaCon(4, Map.of(Columna.NRO_CANDIDATO, "3", Columna.FECHA_NACIMIENTO, "2024-02-29")));

        assertAll(
                () -> assertEquals(List.of(), errores),
                () -> assertEquals(hoy, validas.get(0).fechaNacimiento()),
                () -> assertEquals(ayer, validas.get(1).fechaNacimiento()),
                () -> assertEquals(LocalDate.of(2024, 2, 29), validas.get(2).fechaNacimiento()));
    }

    @ParameterizedTest
    @CsvSource({"H,Masculino", "h,Masculino", "M,Femenino", "m,Femenino"})
    void validarFilas_generoValido_seMapeaAValorDeBd(String entrada, String esperado) {
        DatosFila datos = unicaValida(filaCon(2, Columna.GENERO, entrada));

        assertEquals(esperado, datos.genero());
    }

    @ParameterizedTest
    @ValueSource(strings = {"X", "Masculino", "HM"})
    void validarFilas_generoInvalido_registraError(String valor) {
        List<DatosFila> validas = validar(filaCon(2, Columna.GENERO, valor));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(List.of(new ErrorFila(2, "género '%s' inválido: se esperaba H o M".formatted(valor))),
                        errores));
    }

    @ParameterizedTest
    @CsvSource({"true,true", "TRUE,true", "True,true", "false,false", "FALSE,false"})
    void validarFilas_eliminadoValido_seConvierteABoolean(String entrada, boolean esperado) {
        DatosFila datos = unicaValida(filaCon(2, Columna.ELIMINADO, entrada));

        assertEquals(esperado, datos.eliminado());
    }

    @ParameterizedTest
    @ValueSource(strings = {"si", "1", "0", "verdadero"})
    void validarFilas_eliminadoInvalido_registraError(String valor) {
        List<DatosFila> validas = validar(filaCon(2, Columna.ELIMINADO, valor));

        assertAll(
                () -> assertTrue(validas.isEmpty()),
                () -> assertEquals(List.of(new ErrorFila(2,
                        "valor '%s' inválido en 'Eliminado': se esperaba true o false".formatted(valor))), errores));
    }

    @Test
    void errorFila_formatear_usaFormatoFilaXMotivo() {
        assertEquals("Fila 5: motivo de prueba", new ErrorFila(5, "motivo de prueba").formatear());
    }

    @ParameterizedTest
    @CsvSource(value = {"null,null", "'',null", "'   ',null", "' x ',x", "abc,abc"}, nullValues = "null")
    void vacioANull_devuelveNullSiEstaVacioOElTextoRecortado(String entrada, String esperado) {
        assertEquals(esperado, ValidadorFilasCandidatos.vacioANull(entrada));
    }
}
