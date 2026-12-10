package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.dto.CandidatoBusquedaDTO;
import com.sorbeterebanado.capital_humano.dto.EstadoDisponibilidadCandidato;
import com.sorbeterebanado.capital_humano.dto.EvaluacionAltaDTO;
import com.sorbeterebanado.capital_humano.dto.EvaluacionGeneradaDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoBusquedaDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoDetalleDTO;
import com.sorbeterebanado.capital_humano.dto.UltimaEvaluacionConsultorResponseDTO;
import com.sorbeterebanado.capital_humano.service.GestorEvaluacionCandidato;
import com.sorbeterebanado.capital_humano.exportacion.DocumentoExportado;
import com.sorbeterebanado.capital_humano.exportacion.FormatoExportacion;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * API REST para gestionar evaluaciones de los candidatos.
 */
@RestController
@RequestMapping("/evaluaciones")
public class EvaluacionController {

    private final GestorEvaluacionCandidato gestor;

    public EvaluacionController(GestorEvaluacionCandidato gestor) {
        this.gestor = gestor;
    }

    @GetMapping("/candidatos")
    public ResponseEntity<List<CandidatoBusquedaDTO>> buscarCandidatos(
            @RequestParam(required = false) String apellido,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Long nroCandidato,
            @RequestParam(required = false) Set<EstadoDisponibilidadCandidato> estados) {
        return ResponseEntity.ok(gestor.buscarCandidatos(apellido, nombre, nroCandidato, estados));
    }

    @GetMapping("/puestos")
    public ResponseEntity<List<PuestoBusquedaDTO>> buscarPuestos() {
        return ResponseEntity.ok(gestor.buscarPuestos());
    }

    @GetMapping("/puestos/{puestoId}")
    public ResponseEntity<PuestoDetalleDTO> obtenerDetallePuesto(@PathVariable Long puestoId) {
        return ResponseEntity.ok(gestor.obtenerDetallePuesto(puestoId));
    }

    @PostMapping
    public ResponseEntity<EvaluacionGeneradaDTO> generarEvaluacion(
            @Valid @RequestBody EvaluacionAltaDTO datos,
            @RequestHeader(value = "X-Usuario-Ldap", required = false) String usuarioIdLdap) {
        EvaluacionGeneradaDTO generada = gestor.generarEvaluacion(datos, usuarioIdLdap);
        return ResponseEntity.status(HttpStatus.CREATED).body(generada);
    }

    /**
     * Exporta el listado de candidatos y claves de ingreso de una evaluación en
     * formato PDF o Excel.
     *
     * @param evaluacionId identificador de la evaluación generada.
     * @param formato      formato de salida ({@code PDF} o {@code EXCEL}).
     * @return documento binario listo para descargar.
     */
    @GetMapping("/{evaluacionId}/exportar")
    public ResponseEntity<byte[]> exportarClaves(
            @PathVariable Long evaluacionId,
            @RequestParam(defaultValue = "EXCEL") FormatoExportacion formato) {
        DocumentoExportado documento = gestor.exportarClavesEvaluacion(evaluacionId, formato);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(documento.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(documento.nombreArchivo()).build().toString())
                .body(documento.contenido());
    }

    /**
     * Obtiene el resumen de la última evaluación creada por el consultor activo.
     *
     * @param usuarioIdLdap identificador LDAP enviado en el header {@code X-Usuario-Ldap}.
     * @return {@code 200 OK} con el resumen, o {@code 204 No Content} si el consultor aún no creó evaluaciones.
     */
    @GetMapping("/ultima")
    public ResponseEntity<UltimaEvaluacionConsultorResponseDTO> obtenerUltimaEvaluacion(
            @RequestHeader(value = "X-Usuario-Ldap", required = false) String usuarioIdLdap) {
        return gestor.obtenerUltimaEvaluacionConsultor(usuarioIdLdap)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }
}
