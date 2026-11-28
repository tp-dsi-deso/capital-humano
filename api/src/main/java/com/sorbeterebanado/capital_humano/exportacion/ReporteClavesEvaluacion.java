package com.sorbeterebanado.capital_humano.exportacion;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reporte tabular que lista los candidatos incluidos en una evaluación junto
 * con sus claves de acceso al cuestionario.
 */
public class ReporteClavesEvaluacion extends Reporte {

    private static final DateTimeFormatter FORMATO_FECHA_ARCHIVO = DateTimeFormatter.ofPattern("yyyy-MM-dd-HH-mm");
    private static final DateTimeFormatter FORMATO_FECHA_VISIBLE = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final Long codigoEvaluacion;
    private final String puestoNombre;
    private final String empresaNombre;
    private final List<DetalleClaveCandidato> detalles;

    /**
     * Construye un reporte de claves de evaluación.
     *
     * @param codigoEvaluacion identificador de la evaluación generada.
     * @param puestoNombre     nombre del puesto evaluado.
     * @param empresaNombre    nombre de la empresa solicitante (opcional).
     * @param fechaGeneracion  fecha y hora de creación de la evaluación.
     * @param detalles         listado de candidatos con sus claves de acceso.
     * @param exportador       implementación del formato de salida.
     */
    public ReporteClavesEvaluacion(
            Long codigoEvaluacion,
            String puestoNombre,
            String empresaNombre,
            LocalDateTime fechaGeneracion,
            List<DetalleClaveCandidato> detalles,
            IExportadorFormato exportador) {

        super("Claves de acceso - " + validarTextoObligatorio(puestoNombre, "El nombre del puesto es obligatorio."),
                fechaGeneracion,
                exportador);
        this.codigoEvaluacion = Objects.requireNonNull(codigoEvaluacion, "El código de evaluación es obligatorio.");
        this.puestoNombre = puestoNombre.trim();
        this.empresaNombre = empresaNombre != null ? empresaNombre.trim() : "";
        this.detalles = detalles != null ? List.copyOf(detalles) : List.of();
    }

    public Long getCodigoEvaluacion() {
        return codigoEvaluacion;
    }

    public String getPuestoNombre() {
        return puestoNombre;
    }

    public String getEmpresaNombre() {
        return empresaNombre;
    }

    public List<DetalleClaveCandidato> getDetalles() {
        return detalles;
    }

    @Override
    protected Map<String, String> prepararMetadatos() {
        Map<String, String> metadatos = new LinkedHashMap<>();
        metadatos.put("Evaluación", "#" + codigoEvaluacion);
        metadatos.put("Puesto", puestoNombre);
        if (!empresaNombre.isBlank()) {
            metadatos.put("Empresa", empresaNombre);
        }
        metadatos.put("Fecha de generación", getFechaGeneracion().format(FORMATO_FECHA_VISIBLE));
        metadatos.put("Total de candidatos", String.valueOf(detalles.size()));
        return metadatos;
    }

    @Override
    protected String construirNombreBaseArchivo() {
        return getFechaGeneracion().format(FORMATO_FECHA_ARCHIVO) + "-" + sanearNombreArchivo(puestoNombre);
    }

    @Override
    public List<String> prepararEncabezados() {
        return List.of(
                "N° Candidato",
                "Apellido",
                "Nombre",
                "Tipo Doc.",
                "Nro. Documento",
                "Clave de ingreso");
    }

    @Override
    public List<List<String>> prepararFilas() {
        return detalles.stream()
                .map(d -> List.of(
                        String.valueOf(d.nroCandidato()),
                        valorSeguro(d.apellidoCandidato()),
                        valorSeguro(d.nombreCandidato()),
                        valorSeguro(d.tipoDocumento()),
                        valorSeguro(d.nroDocumento()),
                        d.claveAcceso()))
                .toList();
    }

    private static String validarTextoObligatorio(String valor, String mensaje) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException(mensaje);
        }
        return valor.trim();
    }

    private String valorSeguro(String valor) {
        return valor == null ? "" : valor;
    }
}