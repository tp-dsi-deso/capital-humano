package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.dto.DetalleCandidatoEvaluacionesDTO;
import com.sorbeterebanado.capital_humano.dto.EvaluacionResumenDTO;
import com.sorbeterebanado.capital_humano.dto.OrdenMeritoDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoOrdenMeritoDTO;
import com.sorbeterebanado.capital_humano.service.GestorReportesOrdenMerito;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

//API Rest Caso de Uso 28: Orden de merito

@RestController
@RequestMapping("/orden-merito")
@RequiredArgsConstructor
public class OrdenMeritoController {

    private final GestorReportesOrdenMerito gestor;

    //Busca puestos por código, nombre y empresa (todos opcionales) 
    @GetMapping("/puestos")
    public ResponseEntity<List<PuestoOrdenMeritoDTO>> buscarPuestos(
            @RequestParam(required = false) Long codigo,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) String empresa) {
        return ResponseEntity.ok(gestor.buscarPuestos(codigo, nombre, empresa));
    }

    // Lista las evaluaciones de un puesto (vacía si no tiene) 
    @GetMapping("/puestos/{id}/evaluaciones")
    public ResponseEntity<List<EvaluacionResumenDTO>> obtenerEvaluaciones(@PathVariable Long id) {
        return ResponseEntity.ok(gestor.obtenerEvaluacionesDisponibles(id));
    }

    // Calcula el orden de mérito de un puesto para las evaluaciones elegidas
    @GetMapping("/calcular")
    public ResponseEntity<OrdenMeritoDTO> calcular(
            @RequestParam Long puestoId,
            @RequestParam("evaluaciones") List<Long> evaluacionesIds,
            @RequestHeader(value = "X-Usuario-Ldap", required = false, defaultValue = "-") String consultor) {
        return ResponseEntity.ok(gestor.generarOrdenMerito(puestoId, evaluacionesIds, consultor));
    }

    // Desglose por evaluación de un candidato
    @GetMapping("/candidatos/{id}/detalle")
    public ResponseEntity<DetalleCandidatoEvaluacionesDTO> detalleCandidato(
            @PathVariable Long id,
            @RequestParam("evaluaciones") List<Long> evaluacionesIds) {
        return ResponseEntity.ok(gestor.obtenerDetalleCandidato(id, evaluacionesIds));
    }
}
