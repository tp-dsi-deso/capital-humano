package com.sorbeterebanado.capital_humano.exportacion;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reporte tabular que consolida el orden de mérito de candidatos aptos y no
 * aptos para un puesto y un conjunto de evaluaciones.
 */
public class ReporteOrdenMerito extends Reporte {

    private static final DateTimeFormatter FORMATO_FECHA_ARCHIVO = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");
    private static final DateTimeFormatter FORMATO_FECHA_VISIBLE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final String puestoNombre;
    private final String empresaNombre;
    private final String evaluacionesConsideradas;
    private final String consultorEmisor;
    private final List<DetalleOrdenMerito> detalles;

    /**
     * Construye un reporte de orden de mérito.
     *
     * @param puestoNombre             nombre del puesto evaluado.
     * @param empresaNombre            nombre de la empresa cliente.
     * @param evaluacionesConsideradas descripción de las evaluaciones incluidas.
     * @param consultorEmisor          identificador del consultor que emite el reporte.
     * @param fechaGeneracion          fecha y hora de emisión del reporte.
     * @param detalles                 listado ordenado de candidatos aptos y no aptos.
     * @param exportador               implementación del formato de salida.
     */
    public ReporteOrdenMerito(
            String puestoNombre,
            String empresaNombre,
            String evaluacionesConsideradas,
            String consultorEmisor,
            LocalDateTime fechaGeneracion,
            List<DetalleOrdenMerito> detalles,
            IExportadorFormato exportador) {

        super("Orden de mérito - " + validarTextoObligatorio(puestoNombre, "El nombre del puesto es obligatorio."),
                fechaGeneracion,
                exportador);
        this.puestoNombre = puestoNombre.trim();
        this.empresaNombre = validarTextoObligatorio(empresaNombre, "El nombre de la empresa es obligatorio.");
        this.evaluacionesConsideradas = evaluacionesConsideradas != null ? evaluacionesConsideradas.trim() : "";
        this.consultorEmisor = consultorEmisor != null ? consultorEmisor.trim() : "";
        this.detalles = detalles != null ? List.copyOf(detalles) : List.of();
    }

    public String getPuestoNombre() {
        return puestoNombre;
    }

    public String getEmpresaNombre() {
        return empresaNombre;
    }

    public String getEvaluacionesConsideradas() {
        return evaluacionesConsideradas;
    }

    public String getConsultorEmisor() {
        return consultorEmisor;
    }

    public List<DetalleOrdenMerito> getDetalles() {
        return detalles;
    }

    @Override
    protected Map<String, String> prepararMetadatos() {
        long totalAptos = detalles.stream().filter(DetalleOrdenMerito::apto).count();
        long totalNoAptos = detalles.size() - totalAptos;

        Map<String, String> metadatos = new LinkedHashMap<>();
        metadatos.put("Puesto", puestoNombre);
        metadatos.put("Empresa", empresaNombre);
        if (!evaluacionesConsideradas.isBlank()) {
            metadatos.put("Evaluaciones", evaluacionesConsideradas);
        }
        metadatos.put("Fecha de emisión", getFechaGeneracion().format(FORMATO_FECHA_VISIBLE));
        if (!consultorEmisor.isBlank()) {
            metadatos.put("Consultor emisor", consultorEmisor);
        }
        metadatos.put("Total aptos", String.valueOf(totalAptos));
        metadatos.put("Total no aptos", String.valueOf(totalNoAptos));
        return metadatos;
    }

    @Override
    protected String construirNombreBaseArchivo() {
        return getFechaGeneracion().format(FORMATO_FECHA_ARCHIVO)
                + "-OrdenMerito-"
                + sanearNombreArchivo(puestoNombre);
    }

    @Override
    public List<String> prepararEncabezados() {
        return List.of(
                "Clasificación",
                "Posición",
                "N° Candidato",
                "Apellido",
                "Nombre",
                "Documento",
                "Puntaje",
                "Observaciones");
    }

    @Override
    public List<List<String>> prepararFilas() {
        return detalles.stream()
                .map(d -> List.of(
                        d.apto() ? "Apto" : "No apto",
                        d.posicion() != null ? String.valueOf(d.posicion()) : "-",
                        String.valueOf(d.nroCandidato()),
                        valorSeguro(d.apellidoCandidato()),
                        valorSeguro(d.nombreCandidato()),
                        formatearDocumento(d.tipoDocumento(), d.nroDocumento()),
                        d.puntajeObtenido() != null
                                ? d.puntajeObtenido().setScale(2, RoundingMode.HALF_UP).toPlainString()
                                : "-",
                        formatearObservacion(d)))
                .toList();
    }

    private static String validarTextoObligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.trim();
    }

    private String formatearDocumento(String tipo, String numero) {
        String combinado = (valorSeguro(tipo) + " " + valorSeguro(numero)).trim();
        return combinado.isEmpty() ? "-" : combinado;
    }

    private String formatearObservacion(DetalleOrdenMerito detalle) {
        if (detalle.apto()) {
            return "-";
        }
        if (detalle.motivoNoApto() == null || detalle.motivoNoApto().isBlank()) {
            return "No alcanza los requisitos mínimos";
        }
        return detalle.motivoNoApto().trim();
    }

    private String valorSeguro(String valor) {
        return valor == null ? "" : valor;
    }
}