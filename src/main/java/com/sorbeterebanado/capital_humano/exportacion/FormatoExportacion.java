package com.sorbeterebanado.capital_humano.exportacion;

/**
 * Formatos de archivo soportados para la exportación de reportes.
 */
public enum FormatoExportacion {

    PDF("application/pdf", ".pdf"),
    EXCEL("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", ".xlsx");

    private final String contentType;
    private final String extension;

    FormatoExportacion(String contentType, String extension) {
        this.contentType = contentType;
        this.extension = extension;
    }

    /**
     * Devuelve el tipo MIME asociado al formato.
     *
     * @return valor apto para la cabecera HTTP {@code Content-Type}.
     */
    public String getContentType() {
        return contentType;
    }

    /**
     * Devuelve la extensión del archivo incluyendo el punto inicial.
     *
     * @return extensión del formato (por ejemplo, {@code ".pdf"} o {@code ".xlsx"}).
     */
    public String getExtension() {
        return extension;
    }
}