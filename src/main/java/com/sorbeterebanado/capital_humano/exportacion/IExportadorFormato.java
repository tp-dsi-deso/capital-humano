package com.sorbeterebanado.capital_humano.exportacion;

import java.util.List;
import java.util.Map;

/**
 * Contrato del implementador en el patrón Bridge para serializar documentos
 * tabulares en un formato de archivo concreto.
 */
public interface IExportadorFormato {

    /**
     * Identifica el formato de salida que produce esta implementación.
     *
     * @return formato soportado por el exportador.
     */
    FormatoExportacion getFormato();

    /**
     * Genera la representación binaria de un documento tabular en memoria.
     *
     * @param titulo      título principal del documento.
     * @param metadatos   pares clave-valor opcionales para la cabecera (por ejemplo,
     *                    puesto, empresa o fecha de emisión); puede ser nulo o vacío.
     * @param encabezados nombres de las columnas de la tabla; no puede ser vacío.
     * @param filas       filas de datos alineadas con {@code encabezados}; puede ser
     *                    nulo o vacío si el reporte no tiene registros.
     * @return contenido binario del archivo generado.
     * @throws IllegalArgumentException si el título está vacío o no se informan
     *                                  encabezados.
     * @throws IllegalStateException    si ocurre un error técnico al construir el
     *                                  archivo.
     */
    byte[] exportarDocumento(
            String titulo,
            Map<String, String> metadatos,
            List<String> encabezados,
            List<List<String>> filas);
}