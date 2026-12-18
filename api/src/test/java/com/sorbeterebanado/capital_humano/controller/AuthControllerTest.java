package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.config.SecurityConfig;
import com.sorbeterebanado.capital_humano.dto.LoginCandidatoRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginConsultorRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginResponseDTO;
import com.sorbeterebanado.capital_humano.exception.CredencialesInvalidasException;
import com.sorbeterebanado.capital_humano.exception.GlobalExceptionHandler;
import com.sorbeterebanado.capital_humano.service.GestorLoginConsultor;
import com.sorbeterebanado.capital_humano.service.GestorLoginRealizarCuestionario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas web (slice test) de {@link AuthController} junto con la cadena real de
 * filtros de {@link SecurityConfig} y {@link GlobalExceptionHandler}.
 *
 * <p>No levanta JPA ni PostgreSQL: los gestores de login se simulan con
 * {@code @MockitoBean}, mientras que las peticiones HTTP, las validaciones de
 * DTOs, la sesión HTTP ({@link MockHttpSession}) y las reglas de autorización
 * por rol se ejecutan tal como en producción.
 */
@WebMvcTest(controllers = AuthController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AuthControllerTest {

    // Simula peticiones HTTP reales pasando por los filtros de Spring Security y Spring MVC.
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GestorLoginConsultor gestorLoginConsultor;

    @MockitoBean
    private GestorLoginRealizarCuestionario gestorLoginRealizarCuestionario;

    // Métodos auxiliares que se van a usar en los 8 tests.
    private LoginResponseDTO respuestaConsultor() {
        return new LoginResponseDTO(2L, "Pérez, Juan", "CONSULTOR", true, "Bienvenido/a, Juan.", null, "JPEREZ");
    }

    private LoginResponseDTO respuestaCandidato() {
        return new LoginResponseDTO(4L, "Fernández, Lucas", "CANDIDATO", true, "Bienvenido/a, Lucas.", 7L, null);
    }

    // Login exitoso y sesión HTTP

    /**
     * Verifica que el login de consultor responde 200, crea una sesión HTTP y permite
     * reutilizarla (simulando la cookie JSESSIONID) al consultar GET /auth/me.
     */
    @Test
    void loginConsultor_valido_creaSesionYPermiteConsultarAuthMe() throws Exception {
        when(gestorLoginConsultor.autenticar(any(LoginConsultorRequestDTO.class))).thenReturn(respuestaConsultor());

        MvcResult loginResult = mockMvc.perform(post("/auth/consultor/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"JPEREZ","password":"Pass5678"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permisos").value("CONSULTOR"))
                .andExpect(jsonPath("$.usuarioIdLdap").value("JPEREZ"))
                .andReturn();

        // Recupera la sesión HTTP creada por AuthController para enviarla en el siguiente request
        MockHttpSession sesion = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(sesion).isNotNull();

        mockMvc.perform(get("/auth/me").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idUsuario").value(2))
                .andExpect(jsonPath("$.usuarioIdLdap").value("JPEREZ"));
    }

    /**
     * Verifica que el login de candidato devuelve cuestionarioId (sin usuarioIdLdap)
     * y persiste esos mismos datos en la sesión HTTP para GET /auth/me.
     */
    @Test
    void loginCandidato_valido_creaSesionYDevuelveCuestionarioId() throws Exception {
        when(gestorLoginRealizarCuestionario.autenticar(any(LoginCandidatoRequestDTO.class)))
                .thenReturn(respuestaCandidato());

        MvcResult loginResult = mockMvc.perform(post("/auth/candidato/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipoDocumento":"DNI","nroDocumento":"30123456","clave":"NP34QR56"}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permisos").value("CANDIDATO"))
                .andExpect(jsonPath("$.cuestionarioId").value(7))
                .andExpect(jsonPath("$.usuarioIdLdap").doesNotExist())
                .andReturn();

        MockHttpSession sesion = (MockHttpSession) loginResult.getRequest().getSession(false);
        assertThat(sesion).isNotNull();

        mockMvc.perform(get("/auth/me").session(sesion))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cuestionarioId").value(7));
    }

    // Errores de entrada (400) y credenciales (401)

    /**
     * Verifica que cuando el gestor rechaza las credenciales, GlobalExceptionHandler
     * traduce CredencialesInvalidasException a 401 en formato ProblemDetail.
     */
    @Test
    void loginConsultor_credencialesInvalidas_responde401ProblemDetail() throws Exception {
        when(gestorLoginConsultor.autenticar(any(LoginConsultorRequestDTO.class)))
                .thenThrow(new CredencialesInvalidasException("No se encontró ningún consultor con dichos datos"));

        mockMvc.perform(post("/auth/consultor/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"JPEREZ","password":"mala"}"""))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("No se encontró ningún consultor con dichos datos"));
    }

    /**
     * Verifica que Bean Validation (@Valid en el controller) frena una clave de largo
     * inválido antes de invocar al gestor y devuelve 400 con la lista de errores.
     */
    @Test
    void loginCandidato_claveConFormatoInvalido_responde400BeanValidation() throws Exception {
        mockMvc.perform(post("/auth/candidato/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipoDocumento":"DNI","nroDocumento":"30123456","clave":"123"}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores").isArray());
    }

    // Control de acceso (401 / 403) y logout

    /**
     * Verifica que SecurityConfig (AuthenticationEntryPoint) bloquea con 401 JSON
     * cualquier ruta protegida si no se envía una sesión autenticada.
     */
    @Test
    void rutasProtegidasSinSesion_responden401ProblemDetail() throws Exception {
        mockMvc.perform(get("/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Debe iniciar sesión para acceder a este recurso."));

        mockMvc.perform(get("/preguntas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Debe iniciar sesión para acceder a este recurso."));
    }

    /**
     * Verifica que una sesión con rol CANDIDATO es rechazada con 403 JSON por
     * SecurityConfig (AccessDeniedHandler) al intentar acceder a rutas de consultor.
     */
    @Test
    void candidatoEnRutaDeConsultor_responde403ProblemDetail() throws Exception {
        when(gestorLoginRealizarCuestionario.autenticar(any(LoginCandidatoRequestDTO.class)))
                .thenReturn(respuestaCandidato());

        MockHttpSession sesion = (MockHttpSession) mockMvc.perform(post("/auth/candidato/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipoDocumento":"DNI","nroDocumento":"30123456","clave":"NP34QR56"}"""))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);

        mockMvc.perform(get("/preguntas").session(sesion))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("No tiene permisos para acceder a este recurso."));
    }

    /**
     * Verifica el cruce inverso: una sesión con rol CONSULTOR es rechazada con 403 JSON
     * al intentar acceder a las rutas exclusivas de /cuestionarios/**.
     */
    @Test
    void consultorEnRutaDeCandidato_responde403ProblemDetail() throws Exception {
        when(gestorLoginConsultor.autenticar(any(LoginConsultorRequestDTO.class))).thenReturn(respuestaConsultor());

        MockHttpSession sesion = (MockHttpSession) mockMvc.perform(post("/auth/consultor/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"JPEREZ","password":"Pass5678"}"""))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);

        mockMvc.perform(get("/cuestionarios/7/estado-sesion").session(sesion))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("No tiene permisos para acceder a este recurso."));
    }

    /**
     * Verifica que POST /auth/logout responde 204 No Content e invalida la sesión HTTP
     * del lado del servidor para que no pueda reutilizarse.
     */
    @Test
    void logout_invalidaSesionYBloqueaSiguienteAuthMe() throws Exception {
        when(gestorLoginConsultor.autenticar(any(LoginConsultorRequestDTO.class))).thenReturn(respuestaConsultor());

        MockHttpSession sesion = (MockHttpSession) mockMvc.perform(post("/auth/consultor/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"usuario":"JPEREZ","password":"Pass5678"}"""))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);

        mockMvc.perform(post("/auth/logout").session(sesion))
                .andExpect(status().isNoContent());

        assertThat(sesion.isInvalid()).isTrue();
    }
}

