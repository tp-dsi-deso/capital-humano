package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.dto.DetalleCandidatoEvaluacionesDTO;
import com.sorbeterebanado.capital_humano.dto.EvaluacionResumenDTO;
import com.sorbeterebanado.capital_humano.dto.OrdenMeritoDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoOrdenMeritoDTO;
import com.sorbeterebanado.capital_humano.exportacion.DocumentoExportado;
import com.sorbeterebanado.capital_humano.exportacion.FormatoExportacion;
import com.sorbeterebanado.capital_humano.service.GestorReportesOrdenMerito;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST para la consulta, cálculo y exportación del orden de mérito de
 * candidatos por puesto y evaluaciones.
 */
@RestController
@RequestMapping("/orden-merito")
@RequiredArgsConstructor
public class OrdenMeritoController {

    private final GestorReportesOrdenMerito gestor;

    /**
     * Busca puestos activos filtrando opcionalmente por código, nombre y empresa.
     *
     * @param codigo  identificador exacto del puesto.
     * @param nombre  texto parcial del nombre del puesto.
     * @param empresa texto parcial del nombre de la empresa.
     * @return lista de puestos coincidentes con conteos de candidatos y
     *         evaluaciones.
     */
    @GetMapping("/puestos")
    public ResponseEntity<List<PuestoOrdenMeritoDTO>> buscarPuestos(
            @RequestParam(required = false) Long codigo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String empresa) {
        return ResponseEntity.ok(gestor.buscarPuestos(codigo, nombre, empresa));
    }

    /**
     * Lista las evaluaciones disponibles para un puesto.
     *
     * @param id identificador del puesto.
     * @return evaluaciones del puesto, o lista vacía si aún no posee.
     */
    @GetMapping("/puestos/{id}/evaluaciones")
    public ResponseEntity<List<EvaluacionResumenDTO>> obtenerEvaluaciones(@PathVariable Long id) {
        return ResponseEntity.ok(gestor.obtenerEvaluacionesDisponibles(id));
    }

    /**
     * Calcula el orden de mérito de un puesto para las evaluaciones indicadas.
     *
     * @param puestoId        identificador del puesto.
     * @param evaluacionesIds evaluaciones seleccionadas.
     * @param consultor       identificador LDAP del consultor emisor.
     * @return listado clasificado de candidatos aptos y no aptos.
     */
    @GetMapping("/calcular")
    public ResponseEntity<OrdenMeritoDTO> calcular(
            @RequestParam Long puestoId,
            @RequestParam("evaluaciones") List<Long> evaluacionesIds,
            @RequestHeader(value = "X-Usuario-Ldap", required = false, defaultValue = "-") String consultor) {
        return ResponseEntity.ok(gestor.generarOrdenMerito(puestoId, evaluacionesIds, consultor));
    }

    /**
     * Obtiene el desglose individual por evaluación de un candidato.
     *
     * @param id              identificador del candidato.
     * @param evaluacionesIds evaluaciones consideradas.
     * @return detalle de cuestionarios, fechas y accesos del candidato.
     */
    @GetMapping("/candidatos/{id}/detalle")
    public ResponseEntity<DetalleCandidatoEvaluacionesDTO> detalleCandidato(
            @PathVariable Long id,
            @RequestParam("evaluaciones") List<Long> evaluacionesIds) {
        return ResponseEntity.ok(gestor.obtenerDetalleCandidato(id, evaluacionesIds));
    }

    /**
     * Exporta el orden de mérito en formato PDF o Excel.
     *
     * @param puestoId        identificador del puesto.
     * @param evaluacionesIds evaluaciones seleccionadas.
     * @param formato         formato de salida ({@code PDF} o {@code EXCEL}).
     * @param consultor       identificador LDAP del consultor emisor.
     * @return documento binario listo para descargar o imprimir.
     */
    @GetMapping("/exportar")
    public ResponseEntity<byte[]> exportar(
            @RequestParam Long puestoId,
            @RequestParam("evaluaciones") List<Long> evaluacionesIds,
            @RequestParam(defaultValue = "PDF") FormatoExportacion formato,
            @RequestHeader(value = "X-Usuario-Ldap", required = false, defaultValue = "-") String consultor) {
        DocumentoExportado documento = gestor.exportarOrdenMerito(puestoId, evaluacionesIds, formato, consultor);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(documento.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(documento.nombreArchivo()).build().toString())
                .body(documento.contenido());
    }
}