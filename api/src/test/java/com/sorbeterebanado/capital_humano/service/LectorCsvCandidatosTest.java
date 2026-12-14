package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.Columna;
import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.ContenidoCsv;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LectorCsvCandidatosTest {
    private static final String MSG_EXTENSION = "El archivo seleccionado debe tener extensión .csv";
    private static final String INICIO_MSG_VACIO = "El archivo CSV está vacío o no tiene cabecera/datos válidos.";
    private static final String FILA_DATOS = "1;Pérez;Ana;12345678;DNI;1990-05-20;H;Argentina;ana@mail.com;Universitario;false";

    private LectorCsvCandidatos lector;

    @BeforeEach
    void setUp() {
        lector = new LectorCsvCandidatos();
    }

    private static String cabecera(Columna... excluidas) {
        Set<Columna> fuera = Set.of(excluidas);
        return Arrays.stream(Columna.values())
                .filter(c -> !fuera.contains(c))
                .map(c -> c.titulo)
                .collect(Collectors.joining(";"));
    }

    private static MockMultipartFile csv(String nombre, String contenido) {
        return new MockMultipartFile("archivo", nombre, "text/csv", contenido.getBytes(StandardCharsets.UTF_8));
    }

    private ValidacionNegocioException assertLanza(MultipartFile archivo) {
        return assertThrows(ValidacionNegocioException.class, () -> lector.leer(archivo));
    }

    private static void assertMensajeVacio(ValidacionNegocioException ex) {
        assertTrue(ex.getMessage().startsWith(INICIO_MSG_VACIO), ex.getMessage());
    }

    @Test
    void leer_archivoNulo_lanzaExtensionInvalida() {
        ValidacionNegocioException ex = assertLanza(null);

        assertEquals(MSG_EXTENSION, ex.getMessage());
    }

    @Test
    void leer_nombreOriginalNulo_lanzaExtensionInvalida() {
        MultipartFile archivo = mock(MultipartFile.class);
        when(archivo.getOriginalFilename()).thenReturn(null);

        ValidacionNegocioException ex = assertLanza(archivo);

        assertEquals(MSG_EXTENSION, ex.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"datos.txt", "datos", "datos.csv.bak", "csv", "datos.xlsx"})
    void leer_extensionDistintaDeCsv_lanzaExtensionInvalida(String nombre) {
        ValidacionNegocioException ex = assertLanza(csv(nombre, cabecera() + "\n" + FILA_DATOS));

        assertEquals(MSG_EXTENSION, ex.getMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = {"datos.csv", "DATOS.CSV", "Datos.Csv"})
    void leer_extensionCsvInsensibleAMayusculas_esValida(String nombre) {
        ContenidoCsv contenido = lector.leer(csv(nombre, cabecera() + "\n" + FILA_DATOS));

        assertEquals(1, contenido.filas().size());
    }

    @Test
    void leer_archivoVacio_lanzaMensajeVacio() {
        MockMultipartFile vacio = new MockMultipartFile("archivo", "datos.csv", "text/csv", new byte[0]);

        assertMensajeVacio(assertLanza(vacio));
    }

    @Test
    void leer_cabeceraNula_lanzaMensajeVacio() throws IOException {
        MultipartFile archivo = mock(MultipartFile.class);
        when(archivo.getOriginalFilename()).thenReturn("datos.csv");
        when(archivo.isEmpty()).thenReturn(false);
        when(archivo.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));

        assertMensajeVacio(assertLanza(archivo));
    }

    @Test
    void leer_cabeceraEnBlanco_lanzaMensajeVacio() {
        assertMensajeVacio(assertLanza(csv("datos.csv", "   \r\n" + FILA_DATOS)));
    }

    @Test
    void leer_cabeceraConSoloBomYEspacios_lanzaMensajeVacio() {
        assertMensajeVacio(assertLanza(csv("datos.csv", "\uFEFF  \n" + FILA_DATOS)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\n", "", "\r\n", "\n\n   \n"})
    void leer_soloCabeceraSinFilasDeDatos_lanzaMensajeVacio(String sufijo) {
        assertMensajeVacio(assertLanza(csv("datos.csv", cabecera() + sufijo)));
    }

    @Test
    void leer_byteNuloEnCabecera_lanzaCsvNoValido() {
        String cabeceraConNulo = cabecera().replace("Apellido", "Ape\0llido");

        ValidacionNegocioException ex = assertLanza(csv("datos.csv", cabeceraConNulo + "\n" + FILA_DATOS));

        assertEquals("El archivo no es un CSV de texto válido.", ex.getMessage());
    }

    @Test
    void leer_columnasRepetidasConVariantes_lanzaListandoLasRepetidas() {
        // "GENERO" repite a "Género" (sin tilde/mayúsculas) y "\"Apellido\"" repite a "Apellido" (con comillas)
        String cabeceraRepetida = cabecera() + ";GENERO;\"Apellido\"";

        ValidacionNegocioException ex = assertLanza(csv("datos.csv", cabeceraRepetida + "\n" + FILA_DATOS));

        assertEquals("La cabecera contiene columnas repetidas: GENERO; Apellido", ex.getMessage());
    }

    @Test
    void leer_columnasObligatoriasFaltantes_lanzaListandoLasFaltantes() {
        String sinEmailNiEscolaridad = cabecera(Columna.EMAIL, Columna.ESCOLARIDAD);

        ValidacionNegocioException ex = assertLanza(csv("datos.csv", sinEmailNiEscolaridad + "\n" + FILA_DATOS));

        assertTrue(ex.getMessage().startsWith("Faltan columnas obligatorias: Email; Escolaridad. "
                + "Se esperan las columnas (separadas por ';'): "), ex.getMessage());
        assertTrue(ex.getMessage().contains("Nro candidato; Apellido; Nombre"), ex.getMessage());
    }

    @Test
    void leer_ioExceptionAlLeerElStream_lanzaNoSePudoLeer() throws IOException {
        MultipartFile archivo = mock(MultipartFile.class);
        when(archivo.getOriginalFilename()).thenReturn("datos.csv");
        when(archivo.isEmpty()).thenReturn(false);
        when(archivo.getInputStream()).thenThrow(new IOException("disco roto"));

        ValidacionNegocioException ex = assertLanza(archivo);

        assertEquals("No se pudo leer el archivo CSV: disco roto", ex.getMessage());
    }

    @Test
    void leer_cabeceraConBomTildesMayusculasEspaciosComillasYOrdenDistinto_mapeaIndices() {
        String cabeceraLibre = "ELIMINADO; \"género\" ;NRO CANDIDATO;apellido;  Nombre ;Nro   documento;"
                + "\"TIPO DOCUMENTO\";Fecha de nacimiento;nacionalidad;EMAIL;Escolaridad";
        String fila = "false;H;1;Pérez;Ana;12345678;DNI;1990-05-20;Argentina;ana@mail.com;Universitario";

        ContenidoCsv contenido = lector.leer(csv("datos.csv", "\uFEFF" + cabeceraLibre + "\r\n" + fila));

        Map<Columna, Integer> esperado = new EnumMap<>(Columna.class);
        esperado.put(Columna.ELIMINADO, 0);
        esperado.put(Columna.GENERO, 1);
        esperado.put(Columna.NRO_CANDIDATO, 2);
        esperado.put(Columna.APELLIDO, 3);
        esperado.put(Columna.NOMBRE, 4);
        esperado.put(Columna.NRO_DOCUMENTO, 5);
        esperado.put(Columna.TIPO_DOCUMENTO, 6);
        esperado.put(Columna.FECHA_NACIMIENTO, 7);
        esperado.put(Columna.NACIONALIDAD, 8);
        esperado.put(Columna.EMAIL, 9);
        esperado.put(Columna.ESCOLARIDAD, 10);
        assertAll(
                () -> assertEquals(esperado, contenido.indices()),
                () -> assertEquals(11, contenido.totalColumnas()),
                () -> assertEquals(1, contenido.filas().size()),
                () -> assertEquals(2, contenido.filas().get(0).numero()),
                () -> assertArrayEquals(fila.split(";"), contenido.filas().get(0).celdas()));
    }

    @Test
    void leer_filasEnBlancoIntermedias_noSeAgreganPeroConservanNumeroRealDeLinea() {
        String contenido = cabecera() + "\n" + FILA_DATOS + "\n\n   \n" + FILA_DATOS.replaceFirst("^1;", "2;") + "\n";

        ContenidoCsv resultado = lector.leer(csv("datos.csv", contenido));

        assertAll(
                () -> assertEquals(2, resultado.filas().size()),
                () -> assertEquals(2, resultado.filas().get(0).numero()),
                () -> assertEquals(5, resultado.filas().get(1).numero()));
    }

    @Test
    void leer_columnaVaciaExtraEnCabecera_seIgnoraPeroSeCuentaEnTotalColumnas() {
        String fila = FILA_DATOS + ";";

        ContenidoCsv contenido = lector.leer(csv("datos.csv", cabecera() + ";\n" + fila));

        assertAll(
                () -> assertEquals(Columna.values().length + 1, contenido.totalColumnas()),
                () -> assertEquals(Columna.values().length, contenido.indices().size()),
                () -> assertEquals(Columna.values().length + 1, contenido.filas().get(0).celdas().length),
                () -> assertEquals("", contenido.filas().get(0).celdas()[Columna.values().length]));
    }

    @Test
    void leer_celdasVaciasAlFinal_seConservanEnLaFila() {
        String fila = "1;Pérez;Ana;12345678;DNI;1990-05-20;H;;;;false";

        ContenidoCsv contenido = lector.leer(csv("datos.csv", cabecera() + "\n" + fila));

        assertEquals(Columna.values().length, contenido.filas().get(0).celdas().length);
    }

    static Stream<Arguments> casosLimpiar() {
        return Stream.of(
                Arguments.of("  hola  ", "hola"),
                Arguments.of("\"hola\"", "hola"),
                Arguments.of("  \"  hola mundo  \"  ", "hola mundo"),
                Arguments.of("a  b", "a  b"),
                Arguments.of("\"", "\""),
                Arguments.of("\"\"", ""),
                Arguments.of("\"abc", "\"abc"),
                Arguments.of("abc\"", "abc\""),
                Arguments.of("a", "a"),
                Arguments.of("", ""),
                Arguments.of("   ", ""));
    }

    @ParameterizedTest
    @MethodSource("casosLimpiar")
    void limpiar_quitaEspaciosYComillasEnvolventes(String entrada, String esperado) {
        assertEquals(esperado, LectorCsvCandidatos.limpiar(entrada));
    }
}
