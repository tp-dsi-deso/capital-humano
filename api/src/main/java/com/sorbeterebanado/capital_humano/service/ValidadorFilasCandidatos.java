package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.Columna;
import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.ContenidoCsv;
import com.sorbeterebanado.capital_humano.service.LectorCsvCandidatos.FilaCsv;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Validador de las filas del CSV del CU 006 - Importar Candidatos. Controla
 * cantidad de columnas, obligatorios, longitudes máximas, dominios y
 * duplicados dentro del archivo, sin abortar en la primera fila con error:
 * acumula todos los errores con el formato {@code "Fila X: motivo"}.
 */
@Component
public class ValidadorFilasCandidatos {
    private static final Set<String> TIPOS_DOCUMENTO = Set.of("DNI", "LE", "LC", "PP");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("uuuu-MM-dd")
            .withResolverStyle(ResolverStyle.STRICT);

    /**
     * Error puntual de una fila.
     *
     * @param fila   número real de la fila en el archivo.
     * @param motivo descripción del incumplimiento.
     */
    record ErrorFila(int fila, String motivo) {
        /**
         * Da formato de salida al error.
         *
         * @return texto con el formato {@code "Fila X: motivo"}.
         */
        String formatear() {
            return "Fila %d: %s".formatted(fila, motivo);
        }
    }

    /**
     * Datos de una fila ya validados y tipados.
     *
     * @param fila            número real de la fila en el archivo.
     * @param nroCandidato    clave de identidad del candidato.
     * @param apellido        apellido.
     * @param nombre          nombre.
     * @param tipoDocumento   tipo de documento normalizado (DNI, LE, LC o PP).
     * @param nroDocumento    número de documento.
     * @param fechaNacimiento fecha de nacimiento.
     * @param genero          género ya mapeado al valor de BD (Masculino/Femenino).
     * @param nacionalidad    nacionalidad o {@code null}.
     * @param email           email o {@code null}.
     * @param escolaridad     escolaridad o {@code null}.
     * @param eliminado       {@code true} si el CSV pide la baja lógica.
     */
    record DatosFila(int fila, Long nroCandidato, String apellido, String nombre, String tipoDocumento,
            String nroDocumento, LocalDate fechaNacimiento, String genero, String nacionalidad, String email,
            String escolaridad, boolean eliminado) {
    }

    /**
     * Valida todas las filas del CSV (sin abortar en la primera con error) y
     * controla duplicados de {@code nroCandidato}.
     *
     * @param csv     contenido leído del archivo.
     * @param errores lista donde se acumulan los errores de fila encontrados.
     * @return filas completamente válidas, en el orden del archivo.
     */
    List<DatosFila> validarFilas(ContenidoCsv csv, List<ErrorFila> errores) {
        List<DatosFila> validas = new ArrayList<>();
        Map<Long, Integer> nrosVistos = new HashMap<>();
        Map<String, Integer> documentosVistos = new HashMap<>();

        for (FilaCsv fila : csv.filas()) {
            if (fila.celdas().length != csv.totalColumnas()) {
                errores.add(new ErrorFila(fila.numero(),
                        "cantidad de columnas incorrecta (se esperaban %d y se encontraron %d)"
                        .formatted(csv.totalColumnas(), fila.celdas().length)));
                continue;
            }
            DatosFila datos = parsearFila(fila, csv.indices(), errores);
            if (datos == null) {
                continue;
            }
            Integer filaNro = nrosVistos.putIfAbsent(datos.nroCandidato(), fila.numero());
            if (filaNro != null) {
                errores.add(new ErrorFila(fila.numero(),
                        "el Nro candidato %d está repetido en el archivo (ya figura en la fila %d)"
                        .formatted(datos.nroCandidato(), filaNro)));
            }
            if (filaNro == null) {
                validas.add(datos);
            }
        }
        return validas;
    }

    /**
     * Valida y convierte una fila: obligatorios, longitudes máximas y dominios de
     * tipo de documento, fecha, género y eliminado.
     *
     * @param fila    fila con la cantidad correcta de columnas.
     * @param indices posición de cada columna en la fila.
     * @param errores lista donde se acumulan los errores de esta fila.
     * @return datos tipados, o {@code null} si la fila tiene al menos un error.
     */
    private DatosFila parsearFila(FilaCsv fila, Map<Columna, Integer> indices, List<ErrorFila> errores) {
        int n = fila.numero();
        int erroresPrevios = errores.size();
        Map<Columna, String> valores = new EnumMap<>(Columna.class);

        for (Columna columna : Columna.values()) {
            String valor = LectorCsvCandidatos.limpiar(fila.celdas()[indices.get(columna)]);
            valores.put(columna, valor);
            if (valor.isEmpty() && columna.obligatoria) {
                errores.add(new ErrorFila(n, "el campo '%s' es obligatorio".formatted(columna.titulo)));
            } else if (columna.maxLongitud > 0 && valor.length() > columna.maxLongitud) {
                errores.add(new ErrorFila(n, "el campo '%s' debe tener %d caracteres o menos"
                .formatted(columna.titulo, columna.maxLongitud)));
            }
        }

        Long nro = parsearNroCandidato(n, valores.get(Columna.NRO_CANDIDATO), errores);
        String tipoDoc = valores.get(Columna.TIPO_DOCUMENTO).toUpperCase(Locale.ROOT);
        if (!tipoDoc.isEmpty() && !TIPOS_DOCUMENTO.contains(tipoDoc)) {
            errores.add(new ErrorFila(n, "tipo de documento '%s' inválido: se esperaba DNI, LE, LC o PP"
            .formatted(valores.get(Columna.TIPO_DOCUMENTO))));
        }
        LocalDate fecha = parsearFecha(n, valores.get(Columna.FECHA_NACIMIENTO), errores);
        String genero = parsearGenero(n, valores.get(Columna.GENERO), errores);
        Boolean eliminado = parsearEliminado(n, valores.get(Columna.ELIMINADO), errores);

        if (errores.size() > erroresPrevios) {
            return null;
        }
        return new DatosFila(n, nro, valores.get(Columna.APELLIDO), valores.get(Columna.NOMBRE), tipoDoc,
                valores.get(Columna.NRO_DOCUMENTO), fecha, genero,
                vacioANull(valores.get(Columna.NACIONALIDAD)), vacioANull(valores.get(Columna.EMAIL)),
                vacioANull(valores.get(Columna.ESCOLARIDAD)), eliminado);
    }

    /**
     * Convierte el Nro candidato a número entero positivo.
     *
     * @param fila    número de fila del archivo, para informar el error.
     * @param valor   texto de la celda; si está vacío no se registra error (ya lo informa el control de obligatorios).
     * @param errores lista donde se acumulan los errores.
     * @return el número, o {@code null} si está vacío o es inválido.
     */
    private Long parsearNroCandidato(int fila, String valor, List<ErrorFila> errores) {
        if (valor.isEmpty()) {
            return null;
        }
        try {
            long nro = Long.parseLong(valor);
            if (nro > 0) {
                return nro;
            }
        } catch (NumberFormatException ignorada) {
            // se informa abajo
        }
        errores.add(new ErrorFila(fila, "Nro candidato '%s' inválido: se esperaba un número entero positivo".formatted(valor)));
        return null;
    }

    /**
     * Convierte la fecha de nacimiento exigiendo el formato {@code aaaa-mm-dd} y
     * que no sea futura.
     *
     * @param fila    número de fila del archivo, para informar el error.
     * @param valor   texto de la celda; si está vacío no se registra error (ya lo informa el control de obligatorios).
     * @param errores lista donde se acumulan los errores.
     * @return la fecha, o {@code null} si está vacía o es inválida.
     */
    private LocalDate parsearFecha(int fila, String valor, List<ErrorFila> errores) {
        if (valor.isEmpty()) {
            return null;
        }
        try {
            LocalDate fecha = LocalDate.parse(valor, FORMATO_FECHA);
            if (fecha.isAfter(LocalDate.now())) {
                errores.add(new ErrorFila(fila, "fecha de nacimiento '%s' inválida: no puede ser una fecha futura".formatted(valor)));
                return null;
            }
            return fecha;
        } catch (DateTimeParseException e) {
            errores.add(new ErrorFila(fila, "fecha de nacimiento '%s' inválida: se esperaba el formato aaaa-mm-dd".formatted(valor)));
            return null;
        }
    }

    /**
     * Convierte el género del CSV ({@code H} o {@code M}) al valor almacenado en BD.
     *
     * @param fila    número de fila del archivo, para informar el error.
     * @param valor   texto de la celda; si está vacío no se registra error (ya lo informa el control de obligatorios).
     * @param errores lista donde se acumulan los errores.
     * @return {@code "Masculino"} o {@code "Femenino"}, o {@code null} si está vacío o es inválido.
     */
    private String parsearGenero(int fila, String valor, List<ErrorFila> errores) {
        if (valor.isEmpty()) {
            return null;
        }
        if (valor.equalsIgnoreCase("H")) {
            return "Masculino";
        }
        if (valor.equalsIgnoreCase("M")) {
            return "Femenino";
        }
        errores.add(new ErrorFila(fila, "género '%s' inválido: se esperaba H o M".formatted(valor)));
        return null;
    }

    /**
     * Convierte el campo Eliminado aceptando {@code true} o {@code false} sin
     * distinguir mayúsculas.
     *
     * @param fila    número de fila del archivo, para informar el error.
     * @param valor   texto de la celda; si está vacío no se registra error (ya lo informa el control de obligatorios).
     * @param errores lista donde se acumulan los errores.
     * @return el booleano, o {@code null} si está vacío o es inválido.
     */
    private Boolean parsearEliminado(int fila, String valor, List<ErrorFila> errores) {
        if (valor.isEmpty()) {
            return null;
        }
        if (valor.equalsIgnoreCase("true")) {
            return Boolean.TRUE;
        }
        if (valor.equalsIgnoreCase("false")) {
            return Boolean.FALSE;
        }
        errores.add(new ErrorFila(fila, "valor '%s' inválido en 'Eliminado': se esperaba true o false".formatted(valor)));
        return null;
    }

    /**
     * Convierte un texto vacío en {@code null} para campos opcionales.
     *
     * @param valor texto a evaluar.
     * @return {@code null} si es nulo o está en blanco; el texto sin espacios en otro caso.
     */
    static String vacioANull(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }
}
