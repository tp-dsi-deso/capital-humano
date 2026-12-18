package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.dto.CompetenciaAltaRequestDTO;
import com.sorbeterebanado.capital_humano.dto.CompetenciaAltaResponseDTO;
import com.sorbeterebanado.capital_humano.service.GestorCompetencia;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API REST para la gestión de competencias y sus factores asociados.
 */
@RestController
@RequestMapping("/competencias")
public class CompetenciaController {

    private final GestorCompetencia gestor;

    /**
     * Crea el controlador con el gestor de competencias correspondiente.
     *
     * @param gestor servicio encargado de la lógica de negocio de competencias.
     */
    public CompetenciaController(GestorCompetencia gestor) {
        this.gestor = gestor;
    }

    /**
     * Registra una nueva competencia activa junto con sus factores asociados.
     *
     * @param datos         datos de la competencia y su lista ordenada de factores.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return detalle de la competencia creada con código HTTP 201.
     */
    @PostMapping
    public ResponseEntity<CompetenciaAltaResponseDTO> crearCompetencia(
            @Valid @RequestBody CompetenciaAltaRequestDTO datos,
            @RequestHeader(value = "X-Usuario-Ldap", required = false) String usuarioIdLdap) {
        CompetenciaAltaResponseDTO creada = gestor.registrar(datos, usuarioIdLdap);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }
}
