package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.dto.EmpresaResponseDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoAltaRequestDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoAltaResponseDTO;
import com.sorbeterebanado.capital_humano.service.GestorPuesto;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST para la gestión de puestos y la consulta de su catálogo de empresas.
 */
@RestController
@RequestMapping("/puestos")
public class PuestoController {

    private final GestorPuesto gestor;

    /**
     * Crea el controlador con el gestor de puestos correspondiente.
     *
     * @param gestor servicio encargado de la lógica de negocio de puestos.
     */
    public PuestoController(GestorPuesto gestor) {
        this.gestor = gestor;
    }

    /**
     * Lista las empresas activas disponibles para asociar al alta de un puesto.
     *
     * @return lista de empresas activas ordenadas por nombre con código HTTP 200.
     */
    @GetMapping("/empresas")
    public ResponseEntity<List<EmpresaResponseDTO>> listarEmpresas() {
        return ResponseEntity.ok(gestor.listarEmpresas());
    }

    /**
     * Registra un nuevo puesto activo junto con sus competencias requeridas.
     *
     * @param datos         datos del puesto y sus competencias requeridas.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return detalle del puesto creado con código HTTP 201.
     */
    @PostMapping
    public ResponseEntity<PuestoAltaResponseDTO> crearPuesto(
            @Valid @RequestBody PuestoAltaRequestDTO datos,
            @RequestHeader(value = "X-Usuario-Ldap", required = false) String usuarioIdLdap) {
        PuestoAltaResponseDTO creado = gestor.registrar(datos, usuarioIdLdap);
        return ResponseEntity.status(HttpStatus.CREATED).body(creado);
    }
}
