package com.sorbeterebanado.capital_humano.exportacion;

import java.util.Objects;

/**
 * Resultado inmutable de una exportación de reporte en memoria, listo para ser
 * descargado o enviado por HTTP.
 *
 * @param nombreArchivo nombre completo del archivo incluyendo extensión.
 * @param formato       formato en el que fue generado el documento.
 * @param contenido     contenido binario del archivo.
 */
public record DocumentoExportado(
        String nombreArchivo,
        FormatoExportacion formato,
        byte[] contenido) {

    public DocumentoExportado {
        if (nombreArchivo == null || nombreArchivo.isBlank()) {
            throw new IllegalArgumentException("El nombre del archivo es obligatorio.");
        }
        Objects.requireNonNull(formato, "El formato de exportación es obligatorio.");
        Objects.requireNonNull(contenido, "El contenido del documento no puede ser nulo.");
        contenido = contenido.clone();
    }

    /**
     * Devuelve una copia defensiva de los bytes del documento.
     *
     * @return arreglo de bytes del archivo generado.
     */
    @Override
    public byte[] contenido() {
        return contenido.clone();
    }

    /**
     * Devuelve el tipo MIME correspondiente al formato del documento.
     *
     * @return valor de {@code Content-Type}.
     */
    public String contentType() {
        return formato.getContentType();
    }
}