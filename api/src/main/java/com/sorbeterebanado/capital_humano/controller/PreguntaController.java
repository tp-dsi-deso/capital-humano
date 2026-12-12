package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.domain.EstadoUsoPregunta;
import com.sorbeterebanado.capital_humano.dto.CompetenciaCatalogoDTO;
import com.sorbeterebanado.capital_humano.dto.FactorCatalogoDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaAltaDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaBusquedaDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaDetalleDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaModificacionDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaGeneracionIARequestDTO;
import com.sorbeterebanado.capital_humano.dto.PreguntaGeneracionIAResponseDTO;
import com.sorbeterebanado.capital_humano.service.GestorPregunta;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

/**
 * API REST para la gestión del banco de preguntas y sus catálogos de selección.
 */
@RestController
@RequestMapping("/preguntas")
public class PreguntaController {

    private final GestorPregunta gestor;

    public PreguntaController(GestorPregunta gestor) {
        this.gestor = gestor;
    }

    /**
     * Busca preguntas activas filtrando opcionalmente por competencia, factor,
     * nombre y estado de uso.
     *
     * @param competencia texto parcial del nombre de la competencia.
     * @param factor      texto parcial del nombre del factor.
     * @param nombre      texto parcial del nombre de la pregunta.
     * @param estados     estados de uso a incluir.
     * @return lista de preguntas coincidentes.
     */
    @GetMapping
    public ResponseEntity<List<PreguntaBusquedaDTO>> buscarPreguntas(
            @RequestParam(required = false) String competencia,
            @RequestParam(required = false) String factor,
            @RequestParam(required = false) String nombre,
            @RequestParam(required = false) Set<EstadoUsoPregunta> estados) {
        return ResponseEntity.ok(gestor.buscarPreguntas(competencia, factor, nombre, estados));
    }

    /**
     * Lista las competencias activas disponibles para el alta de preguntas.
     *
     * @return lista de competencias activas.
     */
    @GetMapping("/competencias")
    public ResponseEntity<List<CompetenciaCatalogoDTO>> listarCompetencias() {
        return ResponseEntity.ok(gestor.listarCompetencias());
    }

    /**
     * Lista los factores activos asociados a una competencia.
     *
     * @param competenciaId identificador de la competencia.
     * @return lista de factores activos de la competencia.
     */
    @GetMapping("/competencias/{competenciaId}/factores")
    public ResponseEntity<List<FactorCatalogoDTO>> listarFactoresPorCompetencia(
            @PathVariable Long competenciaId) {
        return ResponseEntity.ok(gestor.listarFactoresPorCompetencia(competenciaId));
    }

    /**
     * Obtiene el detalle completo de una pregunta activa con sus opciones.
     *
     * @param id identificador de la pregunta.
     * @return detalle de la pregunta.
     */
    @GetMapping("/{id}")
    public ResponseEntity<PreguntaDetalleDTO> obtenerDetalle(@PathVariable Long id) {
        return ResponseEntity.ok(gestor.buscarPorId(id));
    }

    /**
     * Genera una propuesta de pregunta mediante inteligencia artificial
     * para la competencia y el factor seleccionados.
     *
     * @param datos         datos de la solicitud de generación.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return propuesta de pregunta generada, sin persistir.
     */
    @PostMapping("/generar-ia")
    public ResponseEntity<PreguntaGeneracionIAResponseDTO> generarPreguntaIA(
            @Valid @RequestBody PreguntaGeneracionIARequestDTO datos,
            @RequestHeader(value = "X-Usuario-Ldap", required = false) String usuarioIdLdap) {

        return ResponseEntity.ok(gestor.generarPreguntaIA(datos, usuarioIdLdap));
    }

    /**
     * Registra una nueva pregunta activa con sus opciones ponderadas.
     *
     * @param datos         datos de la pregunta a crear.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return detalle de la pregunta creada con código HTTP 201.
     */
    @PostMapping
    public ResponseEntity<PreguntaDetalleDTO> crearPregunta(
            @Valid @RequestBody PreguntaAltaDTO datos,
            @RequestHeader(value = "X-Usuario-Ldap", required = false) String usuarioIdLdap) {
        PreguntaDetalleDTO creada = gestor.registrar(datos, usuarioIdLdap);
        return ResponseEntity.status(HttpStatus.CREATED).body(creada);
    }

    /**
     * Modifica los datos editables y opciones de una pregunta libre.
     *
     * @param id            identificador de la pregunta a modificar.
     * @param datos         nuevos datos de la pregunta.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return detalle actualizado de la pregunta.
     */
    @PutMapping("/{id}")
    public ResponseEntity<PreguntaDetalleDTO> modificarPregunta(
            @PathVariable Long id,
            @Valid @RequestBody PreguntaModificacionDTO datos,
            @RequestHeader(value = "X-Usuario-Ldap", required = false) String usuarioIdLdap) {
        return ResponseEntity.ok(gestor.modificar(id, datos, usuarioIdLdap));
    }

    /**
     * Realiza la baja lógica de una pregunta libre.
     *
     * @param id            identificador de la pregunta a eliminar.
     * @param usuarioIdLdap identificador LDAP del consultor autenticado.
     * @return respuesta vacía con código HTTP 204.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminarPregunta(
            @PathVariable Long id,
            @RequestHeader(value = "X-Usuario-Ldap", required = false) String usuarioIdLdap) {
        gestor.eliminar(id, usuarioIdLdap);
        return ResponseEntity.noContent().build();
    }
}