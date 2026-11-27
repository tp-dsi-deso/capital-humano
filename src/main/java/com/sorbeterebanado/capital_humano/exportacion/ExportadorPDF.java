package com.sorbeterebanado.capital_humano.exportacion;

import org.openpdf.text.Document;
import org.openpdf.text.DocumentException;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.Rectangle;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Implementación del exportador que renderiza documentos tabulares en formato
 * PDF utilizando OpenPDF.
 */
@Component
public class ExportadorPDF implements IExportadorFormato {

    private static final int UMBRAL_COLUMNAS_APAISADO = 5;

    private static final Color COLOR_PRIMARIO = new Color(37, 46, 78);
    private static final Color COLOR_FILA_ALTERNA = new Color(245, 245, 247);
    private static final Color COLOR_BORDE = new Color(201, 203, 211);
    private static final Color COLOR_TEXTO_SECUNDARIO = new Color(89, 82, 89);

    private static final Font FUENTE_TITULO = FontFactory.getFont(
            FontFactory.HELVETICA_BOLD, 15, COLOR_PRIMARIO);
    private static final Font FUENTE_META_CLAVE = FontFactory.getFont(
            FontFactory.HELVETICA_BOLD, 9, COLOR_PRIMARIO);
    private static final Font FUENTE_META_VALOR = FontFactory.getFont(
            FontFactory.HELVETICA, 9, COLOR_TEXTO_SECUNDARIO);
    private static final Font FUENTE_ENCABEZADO = FontFactory.getFont(
            FontFactory.HELVETICA_BOLD, 9, Color.WHITE);
    private static final Font FUENTE_CELDA = FontFactory.getFont(
            FontFactory.HELVETICA, 9, Color.BLACK);
    private static final Font FUENTE_VACIO = FontFactory.getFont(
            FontFactory.HELVETICA_OBLIQUE, 10, COLOR_TEXTO_SECUNDARIO);

    @Override
    public FormatoExportacion getFormato() {
        return FormatoExportacion.PDF;
    }

    @Override
    public byte[] exportarDocumento(
            String titulo,
            Map<String, String> metadatos,
            List<String> encabezados,
            List<List<String>> filas) {

        validarEntradas(titulo, encabezados);

        Rectangle tamanioPagina = encabezados.size() > UMBRAL_COLUMNAS_APAISADO
                ? PageSize.A4.rotate()
                : PageSize.A4;

        try (ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            Document documento = new Document(tamanioPagina, 32, 32, 36, 36);
            PdfWriter.getInstance(documento, salida);
            documento.open();

            agregarCabecera(documento, titulo.trim(), metadatos);
            agregarTabla(documento, encabezados, filas);

            documento.close();
            return salida.toByteArray();
        } catch (DocumentException | IOException ex) {
            throw new IllegalStateException("Error al generar el documento PDF.", ex);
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

    private void agregarCabecera(Document documento, String titulo, Map<String, String> metadatos) {
        Paragraph parrafoTitulo = new Paragraph(titulo, FUENTE_TITULO);
        parrafoTitulo.setSpacingAfter(8f);
        documento.add(parrafoTitulo);

        if (metadatos != null && !metadatos.isEmpty()) {
            for (Map.Entry<String, String> entrada : metadatos.entrySet()) {
                if (entrada.getKey() == null || entrada.getKey().isBlank()) {
                    continue;
                }
                Paragraph linea = new Paragraph();
                linea.setSpacingAfter(2f);
                linea.add(new Phrase(entrada.getKey() + ": ", FUENTE_META_CLAVE));
                linea.add(new Phrase(valorSeguro(entrada.getValue()), FUENTE_META_VALOR));
                documento.add(linea);
            }
        }
    }

    private void agregarTabla(Document documento, List<String> encabezados, List<List<String>> filas) {
        int columnas = encabezados.size();
        PdfPTable tabla = new PdfPTable(columnas);
        tabla.setWidthPercentage(100f);
        tabla.setSpacingBefore(12f);
        tabla.setHeaderRows(1);

        for (String encabezado : encabezados) {
            tabla.addCell(crearCeldaEncabezado(valorSeguro(encabezado)));
        }

        if (filas == null || filas.isEmpty()) {
            documento.add(tabla);
            Paragraph sinDatos = new Paragraph("No se registraron datos para este reporte.", FUENTE_VACIO);
            sinDatos.setSpacingBefore(10f);
            documento.add(sinDatos);
            return;
        }

        for (int i = 0; i < filas.size(); i++) {
            List<String> fila = filas.get(i);
            boolean esFilaAlterna = (i % 2 == 1);
            for (int col = 0; col < columnas; col++) {
                String valor = (fila != null && col < fila.size()) ? valorSeguro(fila.get(col)) : "";
                tabla.addCell(crearCeldaDato(valor, esFilaAlterna));
            }
        }

        documento.add(tabla);
    }

    private PdfPCell crearCeldaEncabezado(String texto) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, FUENTE_ENCABEZADO));
        celda.setBackgroundColor(COLOR_PRIMARIO);
        celda.setBorderColor(COLOR_PRIMARIO);
        celda.setHorizontalAlignment(Element.ALIGN_LEFT);
        celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
        celda.setPaddingTop(7f);
        celda.setPaddingBottom(7f);
        celda.setPaddingLeft(6f);
        celda.setPaddingRight(6f);
        return celda;
    }

    private PdfPCell crearCeldaDato(String texto, boolean filaAlterna) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, FUENTE_CELDA));
        if (filaAlterna) {
            celda.setBackgroundColor(COLOR_FILA_ALTERNA);
        }
        celda.setBorderColor(COLOR_BORDE);
        celda.setHorizontalAlignment(Element.ALIGN_LEFT);
        celda.setVerticalAlignment(Element.ALIGN_MIDDLE);
        celda.setPaddingTop(5f);
        celda.setPaddingBottom(5f);
        celda.setPaddingLeft(6f);
        celda.setPaddingRight(6f);
        return celda;
    }

    private String valorSeguro(String valor) {
        return valor == null ? "" : valor;
    }
}