package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.dto.LoginCandidatoRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginConsultorRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginResponseDTO;
import com.sorbeterebanado.capital_humano.service.GestorLoginConsultor;
import com.sorbeterebanado.capital_humano.service.GestorLoginRealizarCuestionario;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Controlador REST del login(Autenticar usuario). Expone el inicio de sesión
 * para consultores y candidatos, la consulta de la sesión activa y el cierre
 * de sesión, persistiendo el {@link SecurityContext} en la {@link HttpSession}.
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final GestorLoginConsultor gestorLoginConsultor;
    private final GestorLoginRealizarCuestionario gestorLoginRealizarCuestionario;
    private final SecurityContextRepository securityContextRepository;

    /**
     * Crea el controlador con los gestores de login y el repositorio de sesión.
     *
     * @param gestorLoginConsultor            gestor de autenticación de consultores.
     * @param gestorLoginRealizarCuestionario gestor de autenticación de candidatos.
     * @param securityContextRepository       repositorio para persistir la sesión HTTP.
     */
    public AuthController(
            GestorLoginConsultor gestorLoginConsultor,
            GestorLoginRealizarCuestionario gestorLoginRealizarCuestionario,
            SecurityContextRepository securityContextRepository) {
        this.gestorLoginConsultor = gestorLoginConsultor;
        this.gestorLoginRealizarCuestionario = gestorLoginRealizarCuestionario;
        this.securityContextRepository = securityContextRepository;
    }

    /**
     * Autentica a un consultor (perfil {@code CONSULTOR}) y crea su sesión HTTP.
     *
     * @param request      credenciales de consultor validadas por Bean Validation.
     * @param httpRequest  petición HTTP actual para gestionar la sesión.
     * @param httpResponse respuesta HTTP donde Spring emite la cookie {@code JSESSIONID}.
     * @return datos del consultor autenticado.
     */
    @PostMapping("/consultor/login")
    public ResponseEntity<LoginResponseDTO> loginConsultor(
            @Valid @RequestBody LoginConsultorRequestDTO request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        LoginResponseDTO respuesta = gestorLoginConsultor.autenticar(request);
        establecerSesion(respuesta, httpRequest, httpResponse);
        return ResponseEntity.ok(respuesta);
    }

    /**
     * Autentica a un candidato (perfil {@code CANDIDATO}) y crea su sesión HTTP.
     *
     * @param request      documento y clave de ingreso validados por Bean Validation.
     * @param httpRequest  petición HTTP actual para gestionar la sesión.
     * @param httpResponse respuesta HTTP donde Spring emite la cookie {@code JSESSIONID}.
     * @return datos del candidato autenticado y el id de su cuestionario.
     */
    @PostMapping("/candidato/login")
    public ResponseEntity<LoginResponseDTO> loginCandidato(
            @Valid @RequestBody LoginCandidatoRequestDTO request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        LoginResponseDTO respuesta = gestorLoginRealizarCuestionario.autenticar(request);
        establecerSesion(respuesta, httpRequest, httpResponse);
        return ResponseEntity.ok(respuesta);
    }

    /**
     * Devuelve los datos del usuario correspondiente a la sesión HTTP activa.
     *
     * @param authentication autenticación resuelta por Spring Security desde la sesión.
     * @return datos de sesión del usuario autenticado, o {@code 401} si no hay detalle válido.
     */
    @GetMapping("/me")
    public ResponseEntity<LoginResponseDTO> sesionActual(Authentication authentication) {
        if (authentication != null && authentication.getDetails() instanceof LoginResponseDTO sesion) {
            return ResponseEntity.ok(sesion);
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }

    /**
     * Cierra la sesión activa limpiando el {@link SecurityContext} e invalidando la {@link HttpSession}.
     *
     * @param httpRequest petición HTTP actual.
     * @return respuesta vacía {@code 204 No Content}.
     */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest httpRequest) {
        SecurityContextHolder.clearContext();
        HttpSession sesion = httpRequest.getSession(false);
        if (sesion != null) {
            sesion.invalidate();
        }
        return ResponseEntity.noContent().build();
    }

    /**
     * Registra la autenticación en Spring Security y la persiste en una nueva sesión HTTP
     * (rotando cualquier sesión previa para prevenir fijación de sesión).
     *
     * @param respuesta    datos del usuario autenticado.
     * @param httpRequest  petición HTTP actual.
     * @param httpResponse respuesta HTTP actual.
     */
    private void establecerSesion(
            LoginResponseDTO respuesta,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        HttpSession sesionPrevia = httpRequest.getSession(false);
        if (sesionPrevia != null) {
            sesionPrevia.invalidate();
        }

        String identificador = respuesta.usuarioIdLdap() != null
                ? respuesta.usuarioIdLdap()
                : "CANDIDATO:" + respuesta.idUsuario();
        var autoridad = new SimpleGrantedAuthority("ROLE_" + respuesta.permisos());
        UsernamePasswordAuthenticationToken autenticacion =
                UsernamePasswordAuthenticationToken.authenticated(identificador, null, List.of(autoridad));
        autenticacion.setDetails(respuesta);

        SecurityContext contexto = SecurityContextHolder.createEmptyContext();
        contexto.setAuthentication(autenticacion);
        SecurityContextHolder.setContext(contexto);
        securityContextRepository.saveContext(contexto, httpRequest, httpResponse);
    }
}

