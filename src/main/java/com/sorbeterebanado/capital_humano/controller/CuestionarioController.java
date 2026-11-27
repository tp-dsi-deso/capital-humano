package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.dto.BloquePreguntasDTO;
import com.sorbeterebanado.capital_humano.dto.CuestionarioCerradoDTO;
import com.sorbeterebanado.capital_humano.dto.EstadoSesionCuestionarioDTO;
import com.sorbeterebanado.capital_humano.dto.RespuestaDTO;
import com.sorbeterebanado.capital_humano.dto.ResultadoEnvioBloqueDTO;
import com.sorbeterebanado.capital_humano.service.GestorCompletarCuestionario;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * API REST para la sesión y resolución por bloques de cuestionarios de
 * candidatos.
 */
@RestController
@RequestMapping("/cuestionarios")
public class CuestionarioController {

    private final GestorCompletarCuestionario gestor;

    public CuestionarioController(GestorCompletarCuestionario gestor) {
        this.gestor = gestor;
    }

    /**
     * Evalúa el estado actual de un cuestionario sin consumir ingresos.
     *
     * @param id identificador del cuestionario.
     * @return estado de sesión (instrucciones, reanudación o cierre).
     */
    @GetMapping("/{id}/estado-sesion")
    public ResponseEntity<EstadoSesionCuestionarioDTO> evaluarEstadoSesion(@PathVariable Long id) {
        return ResponseEntity.ok(gestor.evaluarEstadoSesion(id));
    }

    /**
     * Inicia un cuestionario activo, registra el primer ingreso y devuelve el
     * primer bloque de preguntas.
     *
     * @param id identificador del cuestionario.
     * @return datos del primer bloque pendiente.
     */
    @PostMapping("/{id}/iniciar")
    public ResponseEntity<BloquePreguntasDTO> iniciarCuestionario(@PathVariable Long id) {
        return ResponseEntity.ok(gestor.iniciarCuestionario(id));
    }

    /**
     * Reanuda un cuestionario en proceso contabilizando un nuevo ingreso y
     * devuelve el primer bloque pendiente.
     *
     * @param id identificador del cuestionario.
     * @return datos del bloque pendiente a retomar.
     */
    @PostMapping("/{id}/reanudar")
    public ResponseEntity<BloquePreguntasDTO> reanudarCuestionario(@PathVariable Long id) {
        return ResponseEntity.ok(gestor.reanudarCuestionario(id));
    }

    /**
     * Obtiene el bloque pendiente actual sin consumir un nuevo ingreso (útil ante
     * recarga de página durante una sesión activa).
     *
     * @param id identificador del cuestionario.
     * @return datos del bloque pendiente con el tiempo restante actualizado.
     */
    @GetMapping("/{id}/bloque-actual")
    public ResponseEntity<BloquePreguntasDTO> obtenerBloqueActual(@PathVariable Long id) {
        return ResponseEntity.ok(gestor.obtenerBloqueActual(id));
    }

    /**
     * Registra las respuestas de un bloque y avanza al siguiente o finaliza el
     * cuestionario calculando los puntajes si era el último.
     *
     * @param id         identificador del cuestionario.
     * @param nroBloque  número secuencial del bloque respondido.
     * @param respuestas respuestas elegidas para las preguntas del bloque.
     * @return siguiente bloque pendiente o resumen de finalización.
     */
    @PostMapping("/{id}/bloques/{nroBloque}/respuestas")
    public ResponseEntity<ResultadoEnvioBloqueDTO> guardarRespuestasBloque(
            @PathVariable Long id,
            @PathVariable int nroBloque,
            @RequestBody List<RespuestaDTO> respuestas) {
        return ResponseEntity.ok(gestor.guardarRespuestasBloque(id, nroBloque, respuestas));
    }

    /**
     * Registra la expiración de un cuestionario cuando el temporizador llega a
     * cero.
     *
     * @param id identificador del cuestionario.
     * @return detalle del cierre registrado.
     */
    @PostMapping("/{id}/expirar")
    public ResponseEntity<CuestionarioCerradoDTO> registrarExpiracion(@PathVariable Long id) {
        return ResponseEntity.ok(gestor.registrarExpiracion(id));
    }
}