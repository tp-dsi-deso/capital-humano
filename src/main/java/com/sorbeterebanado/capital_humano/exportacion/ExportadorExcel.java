package com.sorbeterebanado.capital_humano.exportacion;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.WorkbookUtil;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Implementación del exportador que genera planillas de cálculo en formato
 * Excel ({@code .xlsx}) utilizando Apache POI.
 */
@Component
public class ExportadorExcel implements IExportadorFormato {

    private static final byte[] RGB_PRIMARIO = new byte[] { (byte) 37, (byte) 46, (byte) 78 };
    private static final byte[] RGB_FILA_ALTERNA = new byte[] { (byte) 245, (byte) 245, (byte) 247 };
    private static final int ANCHO_MIN_CARACTERES = 12;
    private static final int ANCHO_MAX_CARACTERES = 55;

    @Override
    public FormatoExportacion getFormato() {
        return FormatoExportacion.EXCEL;
    }

    @Override
    public byte[] exportarDocumento(
            String titulo,
            Map<String, String> metadatos,
            List<String> encabezados,
            List<List<String>> filas) {

        validarEntradas(titulo, encabezados);

        try (XSSFWorkbook libro = new XSSFWorkbook();
                ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            XSSFSheet hoja = crearHojaCalculo(libro, titulo.trim());
            EstilosExcel estilos = crearEstilos(libro);

            int columnas = encabezados.size();
            int[] anchosMaximos = new int[columnas];
            int filaActual = 0;

            filaActual = escribirTitulo(hoja, titulo.trim(), columnas, estilos.titulo(), filaActual);
            filaActual = escribirMetadatos(hoja, metadatos, estilos, filaActual);
            filaActual = escribirEncabezados(hoja, encabezados, estilos.encabezado(), anchosMaximos, filaActual);
            escribirFilas(hoja, filas, columnas, estilos, anchosMaximos, filaActual);
            ajustarAnchoColumnas(hoja, anchosMaximos);

            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException ex) {
            throw new IllegalStateException("Error al generar el documento Excel.", ex);
        }
    }

    private void validarEntradas(String titulo, List<String> encabezados) {
        if (titulo == null || titulo.isBlank()) {
            throw new IllegalArgumentException("El título del documento es obligatorio.");
        }
        if (encabezados == null || encabezados.isEmpty()) {
            throw new IllegalArgumentException("El documento debe incluir al menos un encabezado.");
        }
    }

    private XSSFSheet crearHojaCalculo(XSSFWorkbook libro, String titulo) {
        String nombreSeguro = WorkbookUtil.createSafeSheetName(titulo);
        return libro.createSheet(nombreSeguro);
    }

    private int escribirTitulo(
            XSSFSheet hoja,
            String titulo,
            int columnas,
            XSSFCellStyle estiloTitulo,
            int filaActual) {

        Row filaTitulo = hoja.createRow(filaActual);
        filaTitulo.setHeightInPoints(24f);
        Cell celda = filaTitulo.createCell(0);
        celda.setCellValue(titulo);
        celda.setCellStyle(estiloTitulo);

        if (columnas > 1) {
            hoja.addMergedRegion(new CellRangeAddress(filaActual, filaActual, 0, columnas - 1));
        }
        return filaActual + 1;
    }

    private int escribirMetadatos(
            XSSFSheet hoja,
            Map<String, String> metadatos,
            EstilosExcel estilos,
            int filaActual) {

        if (metadatos != null && !metadatos.isEmpty()) {
            for (Map.Entry<String, String> entrada : metadatos.entrySet()) {
                if (entrada.getKey() == null || entrada.getKey().isBlank()) {
                    continue;
                }
                Row fila = hoja.createRow(filaActual++);
                Cell celdaClave = fila.createCell(0);
                celdaClave.setCellValue(entrada.getKey());
                celdaClave.setCellStyle(estilos.metaClave());

                Cell celdaValor = fila.createCell(1);
                celdaValor.setCellValue(valorSeguro(entrada.getValue()));
                celdaValor.setCellStyle(estilos.metaValor());
            }
        }
        return filaActual + 1;
    }

    private int escribirEncabezados(
            XSSFSheet hoja,
            List<String> encabezados,
            XSSFCellStyle estiloEncabezado,
            int[] anchosMaximos,
            int filaActual) {

        Row fila = hoja.createRow(filaActual);
        fila.setHeightInPoints(22f);
        for (int col = 0; col < encabezados.size(); col++) {
            String texto = valorSeguro(encabezados.get(col));
            Cell celda = fila.createCell(col);
            celda.setCellValue(texto);
            celda.setCellStyle(estiloEncabezado);
            anchosMaximos[col] = Math.max(anchosMaximos[col], texto.length());
        }
        return filaActual + 1;
    }

    private void escribirFilas(
            XSSFSheet hoja,
            List<List<String>> filas,
            int columnas,
            EstilosExcel estilos,
            int[] anchosMaximos,
            int filaInicial) {

        if (filas == null || filas.isEmpty()) {
            Row filaVacia = hoja.createRow(filaInicial);
            Cell celda = filaVacia.createCell(0);
            celda.setCellValue("No se registraron datos para este reporte.");
            celda.setCellStyle(estilos.metaValor());
            return;
        }

        int filaActual = filaInicial;
        for (int i = 0; i < filas.size(); i++) {
            List<String> datosFila = filas.get(i);
            Row fila = hoja.createRow(filaActual++);
            XSSFCellStyle estilo = (i % 2 == 1) ? estilos.celdaAlterna() : estilos.celda();

            for (int col = 0; col < columnas; col++) {
                String valor = (datosFila != null && col < datosFila.size())
                        ? valorSeguro(datosFila.get(col))
                        : "";
                Cell celda = fila.createCell(col);
                celda.setCellValue(valor);
                celda.setCellStyle(estilo);
                anchosMaximos[col] = Math.max(anchosMaximos[col], valor.length());
            }
        }
    }

    private void ajustarAnchoColumnas(XSSFSheet hoja, int[] anchosMaximos) {
        for (int col = 0; col < anchosMaximos.length; col++) {
            int caracteres = Math.clamp(anchosMaximos[col] + 4, ANCHO_MIN_CARACTERES, ANCHO_MAX_CARACTERES);
            hoja.setColumnWidth(col, caracteres * 256);
        }
    }

    private EstilosExcel crearEstilos(XSSFWorkbook libro) {
        XSSFColor colorPrimario = new XSSFColor(RGB_PRIMARIO, null);
        XSSFColor colorAlterno = new XSSFColor(RGB_FILA_ALTERNA, null);

        XSSFFont fuenteTitulo = libro.createFont();
        fuenteTitulo.setBold(true);
        fuenteTitulo.setFontHeightInPoints((short) 14);
        fuenteTitulo.setColor(colorPrimario);
        XSSFCellStyle estiloTitulo = libro.createCellStyle();
        estiloTitulo.setFont(fuenteTitulo);
        estiloTitulo.setVerticalAlignment(VerticalAlignment.CENTER);

        XSSFFont fuenteMetaClave = libro.createFont();
        fuenteMetaClave.setBold(true);
        fuenteMetaClave.setFontHeightInPoints((short) 10);
        XSSFCellStyle estiloMetaClave = libro.createCellStyle();
        estiloMetaClave.setFont(fuenteMetaClave);

        XSSFFont fuenteMetaValor = libro.createFont();
        fuenteMetaValor.setFontHeightInPoints((short) 10);
        XSSFCellStyle estiloMetaValor = libro.createCellStyle();
        estiloMetaValor.setFont(fuenteMetaValor);

        XSSFFont fuenteEncabezado = libro.createFont();
        fuenteEncabezado.setBold(true);
        fuenteEncabezado.setFontHeightInPoints((short) 10);
        fuenteEncabezado.setColor(IndexedColors.WHITE.getIndex());
        XSSFCellStyle estiloEncabezado = libro.createCellStyle();
        estiloEncabezado.setFont(fuenteEncabezado);
        estiloEncabezado.setFillForegroundColor(colorPrimario);
        estiloEncabezado.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estiloEncabezado.setAlignment(HorizontalAlignment.LEFT);
        estiloEncabezado.setVerticalAlignment(VerticalAlignment.CENTER);
        aplicarBordes(estiloEncabezado);

        XSSFFont fuenteCelda = libro.createFont();
        fuenteCelda.setFontHeightInPoints((short) 10);

        XSSFCellStyle estiloCelda = libro.createCellStyle();
        estiloCelda.setFont(fuenteCelda);
        estiloCelda.setVerticalAlignment(VerticalAlignment.CENTER);
        aplicarBordes(estiloCelda);

        XSSFCellStyle estiloCeldaAlterna = libro.createCellStyle();
        estiloCeldaAlterna.setFont(fuenteCelda);
        estiloCeldaAlterna.setFillForegroundColor(colorAlterno);
        estiloCeldaAlterna.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estiloCeldaAlterna.setVerticalAlignment(VerticalAlignment.CENTER);
        aplicarBordes(estiloCeldaAlterna);

        return new EstilosExcel(
                estiloTitulo,
                estiloMetaClave,
                estiloMetaValor,
                estiloEncabezado,
                estiloCelda,
                estiloCeldaAlterna);
    }

    private void aplicarBordes(XSSFCellStyle estilo) {
        estilo.setBorderTop(BorderStyle.THIN);
        estilo.setBorderBottom(BorderStyle.THIN);
        estilo.setBorderLeft(BorderStyle.THIN);
        estilo.setBorderRight(BorderStyle.THIN);
        estilo.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
    }

    private String valorSeguro(String valor) {
        return valor == null ? "" : valor;
    }

    private record EstilosExcel(
            XSSFCellStyle titulo,
            XSSFCellStyle metaClave,
            XSSFCellStyle metaValor,
            XSSFCellStyle encabezado,
            XSSFCellStyle celda,
            XSSFCellStyle celdaAlterna) {
    }
}