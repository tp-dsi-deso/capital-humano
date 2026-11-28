package com.sorbeterebanado.capital_humano.exportacion;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Abstracción base del patrón Bridge para la generación de reportes tabulares.
 * Desacopla la estructura y datos de cada tipo de reporte del formato de salida
 * concreto provisto por {@link IExportadorFormato}.
 */
public abstract class Reporte {

    private final String titulo;
    private final LocalDateTime fechaGeneracion;
    protected IExportadorFormato exportador;

    /**
     * Crea un reporte asociado a un exportador de formato concreto.
     *
     * @param titulo          título principal del reporte.
     * @param fechaGeneracion fecha y hora de generación; si es nula se usa el
     *                        instante actual.
     * @param exportador      implementación del formato de salida.
     */
    protected Reporte(String titulo, LocalDateTime fechaGeneracion, IExportadorFormato exportador) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("El título del reporte es obligatorio.");
        }
        this.titulo = titulo.trim();
        this.fechaGeneracion = fechaGeneracion != null ? fechaGeneracion : LocalDateTime.now();
        this.exportador = Objects.requireNonNull(exportador, "El exportador de formato es obligatorio.");
    }

    public String getTitulo() {
        return titulo;
    }

    public LocalDateTime getFechaGeneracion() {
        return fechaGeneracion;
    }

    public IExportadorFormato getExportador() {
        return exportador;
    }

    /**
     * Permite cambiar el formato de salida del reporte en tiempo de ejecución
     * sin recrear sus datos.
     *
     * @param exportador nuevo exportador concreto a utilizar.
     */
    public void setExportador(IExportadorFormato exportador) {
        this.exportador = Objects.requireNonNull(exportador, "El exportador de formato es obligatorio.");
    }

    /**
     * Ejecuta la exportación delegando el renderizado binario al implementador
     * configurado en el puente.
     *
     * @return documento generado en memoria con nombre de archivo, formato y bytes.
     */
    public DocumentoExportado exportar() {
        Map<String, String> metadatos = prepararMetadatos();
        List<String> encabezados = prepararEncabezados();
        if (encabezados == null || encabezados.isEmpty()) {
            throw new IllegalArgumentException("El documento debe incluir al menos un encabezado.");
        }
        List<List<String>> filas = prepararFilas();

        byte[] contenido = exportador.exportarDocumento(titulo, metadatos, encabezados, filas);
        FormatoExportacion formato = exportador.getFormato();
        String nombreBase = sanearNombreArchivo(construirNombreBaseArchivo());
        String nombreCompleto = nombreBase + formato.getExtension();

        return new DocumentoExportado(nombreCompleto, formato, contenido);
    }

    /**
     * Prepara los metadatos opcionales que se mostrarán en la cabecera del
     * documento.
     *
     * @return mapa ordenado de etiqueta a valor.
     */
    protected Map<String, String> prepararMetadatos() {
        return Map.of();
    }

    /**
     * Devuelve el nombre base sugerido para el archivo (sin extensión).
     *
     * @return nombre base del archivo.
     */
    protected abstract String construirNombreBaseArchivo();

    /**
     * Prepara los títulos de las columnas del reporte.
     *
     * @return lista ordenada de encabezados.
     */
    public abstract List<String> prepararEncabezados();

    /**
     * Prepara las filas de datos alineadas con los encabezados del reporte.
     *
     * @return lista de filas, cada una representada como lista de valores textuales.
     */
    public abstract List<List<String>> prepararFilas();

    /**
     * Normaliza un texto para usarlo de forma segura dentro de un nombre de archivo
     * (sin tildes ni caracteres inválidos en sistemas de archivos o cabeceras HTTP).
     *
     * @param texto texto original.
     * @return segmento seguro; nunca vacío.
     */
    protected static String sanearNombreArchivo(String texto) {
        if (texto == null || texto.isBlank()) {
            return "reporte";
        }
        String sinAcentos = Normalizer.normalize(texto.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");
        String limpio = sinAcentos.replaceAll("[^a-zA-Z0-9_-]+", "-")
                .replaceAll("-{2,}", "-")
                .replaceAll("^-|-$", "");
        return limpio.isBlank() ? "reporte" : limpio;
    }
}