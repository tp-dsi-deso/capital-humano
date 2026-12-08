package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.exception.ValidacionNegocioException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Lector del CSV del CU 006 - Importar Candidatos. Se encarga de los errores de
 * entrada bloqueantes (extensión, archivo vacío, cabeceras) y de leer el
 * archivo (primera fila con cabeceras, separador {@code ;}, columnas en
 * cualquier orden) devolviendo las filas de datos sin interpretar, con su
 * número real de fila.
 */
@Component
public class LectorCsvCandidatos {
    private static final String SEPARADOR = ";";
    private static final String COLUMNAS_ESPERADAS = Arrays.stream(Columna.values())
            .map(c -> c.titulo)
            .collect(Collectors.joining("; "));
    private static final String MSG_VACIO = "El archivo CSV está vacío o no tiene cabecera/datos válidos. "
            + "Se esperan las columnas (separadas por ';'): " + COLUMNAS_ESPERADAS;

    /**
     * Columnas del CSV del CU 006 con su título esperado, longitud máxima del
     * dominio/BD (0 si no aplica) y si son obligatorias.
     */
    enum Columna {
        NRO_CANDIDATO("Nro candidato", 0, true),
        APELLIDO("Apellido", 100, true),
        NOMBRE("Nombre", 100, true),
        NRO_DOCUMENTO("Nro documento", 20, true),
        TIPO_DOCUMENTO("Tipo documento", 20, true),
        FECHA_NACIMIENTO("Fecha de nacimiento", 0, true),
        GENERO("Género", 0, true),
        NACIONALIDAD("Nacionalidad", 60, false),
        EMAIL("Email", 150, false),
        ESCOLARIDAD("Escolaridad", 100, false),
        ELIMINADO("Eliminado", 0, true);

        final String titulo;
        final String clave;
        final int maxLongitud;
        final boolean obligatoria;

        /**
         * Crea la definición de una columna.
         *
         * @param titulo      nombre de la columna.
         * @param maxLongitud longitud máxima permitida del valor; 0 si no se controla.
         * @param obligatoria {@code true} si la fila no puede traer el valor vacío.
         */
        Columna(String titulo, int maxLongitud, boolean obligatoria) {
            this.titulo = titulo;
            this.clave = normalizarCabecera(titulo);
            this.maxLongitud = maxLongitud;
            this.obligatoria = obligatoria;
        }
    }

    /**
     * Fila de datos del CSV sin interpretar.
     *
     * @param numero número real de la fila en el archivo (la cabecera es la fila 1).
     * @param celdas valores de la fila separados por {@code ;}.
     */
    record FilaCsv(int numero, String[] celdas) {
    }

    /**
     * Contenido leído del CSV.
     *
     * @param indices       posición de cada columna esperada dentro de la fila.
     * @param totalColumnas cantidad de columnas de la cabecera.
     * @param filas         filas de datos no vacías.
     */
    record ContenidoCsv(Map<Columna, Integer> indices, int totalColumnas, List<FilaCsv> filas) {
    }

    /**
     * Valida los errores de entrada y lee el CSV: valida la cabecera (columnas
     * obligatorias en cualquier orden) y reúne las filas de datos no vacías.
     *
     * @param archivo archivo CSV subido por el consultor.
     * @return contenido del CSV con índices de columnas y filas de datos.
     * @throws ValidacionNegocioException si el archivo es nulo, no es .csv, no es texto, está vacío o sin
     *                                    datos, faltan o se repiten columnas, o no puede leerse.
     */
    ContenidoCsv leer(MultipartFile archivo) {
        validarEntrada(archivo);
        try (var reader = new BufferedReader(new InputStreamReader(archivo.getInputStream(), StandardCharsets.UTF_8))) {
            String cabecera = reader.readLine();
            if (cabecera != null) {
                cabecera = cabecera.replace("\uFEFF", "");
            }
            if (cabecera == null || cabecera.isBlank()) {
                throw new ValidacionNegocioException(MSG_VACIO);
            }
            if (cabecera.indexOf('\0') >= 0) {
                throw new ValidacionNegocioException("El archivo no es un CSV de texto válido (extensión .csv).");
            }
            Map<Columna, Integer> indices = mapearCabecera(cabecera);
            int totalColumnas = cabecera.split(SEPARADOR, -1).length;

            List<FilaCsv> filas = new ArrayList<>();
            String linea;
            int numero = 1;
            while ((linea = reader.readLine()) != null) {
                numero++;
                if (!linea.isBlank()) {
                    filas.add(new FilaCsv(numero, linea.split(SEPARADOR, -1)));
                }
            }
            if (filas.isEmpty()) {
                throw new ValidacionNegocioException(MSG_VACIO);
            }
            return new ContenidoCsv(indices, totalColumnas, filas);
        } catch (IOException e) {
            throw new ValidacionNegocioException("No se pudo leer el archivo CSV: " + e.getMessage());
        }
    }

    /**
     * Valida los errores de entrada previos a la lectura:
     * archivo presente, con extensión {@code .csv} y no vacío.
     *
     * @param archivo archivo recibido.
     * @throws ValidacionNegocioException si el archivo es nulo, no es .csv o no tiene contenido.
     */
    private void validarEntrada(MultipartFile archivo) {
        String nombre = archivo == null ? null : archivo.getOriginalFilename();
        if (nombre == null || !nombre.toLowerCase(Locale.ROOT).endsWith(".csv")) {
            throw new ValidacionNegocioException("El archivo seleccionado debe tener extensión .csv");
        }
        if (archivo.isEmpty()) {
            throw new ValidacionNegocioException(MSG_VACIO);
        }
    }

    /**
     * Ubica cada columna esperada en la cabecera, sin importar el orden, mayúsculas
     * ni tildes.
     *
     * @param cabecera primera línea del CSV con los nombres de columnas.
     * @return posición de cada columna esperada.
     * @throws ValidacionNegocioException si faltan columnas obligatorias o hay columnas repetidas.
     */
    private Map<Columna, Integer> mapearCabecera(String cabecera) {
        String[] celdas = cabecera.split(SEPARADOR, -1);
        Map<String, Integer> posiciones = new HashMap<>();
        List<String> repetidas = new ArrayList<>();
        for (int i = 0; i < celdas.length; i++) {
            String clave = normalizarCabecera(limpiar(celdas[i]));
            if (!clave.isEmpty() && posiciones.putIfAbsent(clave, i) != null) {
                repetidas.add(limpiar(celdas[i]));
            }
        }
        if (!repetidas.isEmpty()) {
            throw new ValidacionNegocioException("La cabecera contiene columnas repetidas: " + String.join("; ", repetidas));
        }
        Map<Columna, Integer> indices = new EnumMap<>(Columna.class);
        List<String> faltantes = new ArrayList<>();
        for (Columna columna : Columna.values()) {
            Integer posicion = posiciones.get(columna.clave);
            if (posicion == null) {
                faltantes.add(columna.titulo);
            } else {
                indices.put(columna, posicion);
            }
        }
        if (!faltantes.isEmpty()) {
            throw new ValidacionNegocioException("Faltan columnas obligatorias: " + String.join("; ", faltantes)
                    + ". Se esperan las columnas (separadas por ';'): " + COLUMNAS_ESPERADAS);
        }
        return indices;
    }

    /**
     * Normaliza un nombre de columna para compararlo: sin tildes, en minúsculas y con espacios simples.
     *
     * @param texto nombre de columna original.
     * @return nombre normalizado.
     */
    private static String normalizarCabecera(String texto) {
        String sinTildes = Normalizer.normalize(texto.strip(), Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return sinTildes.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    /**
     * Quita espacios y comillas dobles que envuelvan el valor de una celda.
     *
     * @param valor texto crudo de la celda.
     * @return texto limpio.
     */
    static String limpiar(String valor) {
        String limpio = valor.strip();
        if (limpio.length() >= 2 && limpio.startsWith("\"") && limpio.endsWith("\"")) {
            limpio = limpio.substring(1, limpio.length() - 1).strip();
        }
        return limpio;
    }
}
