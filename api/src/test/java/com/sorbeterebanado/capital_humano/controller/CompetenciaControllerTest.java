package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.config.SecurityConfig;
import com.sorbeterebanado.capital_humano.dto.CompetenciaAltaRequestDTO;
import com.sorbeterebanado.capital_humano.dto.CompetenciaAltaResponseDTO;
import com.sorbeterebanado.capital_humano.dto.FactorAltaResponseDTO;
import com.sorbeterebanado.capital_humano.exception.GlobalExceptionHandler;
import com.sorbeterebanado.capital_humano.exception.ReglaNegocioException;
import com.sorbeterebanado.capital_humano.service.GestorCompetencia;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas web de {@link CompetenciaController} con {@link SecurityConfig} y
 * {@link GlobalExceptionHandler} activos y {@link GestorCompetencia} simulado.
 */
@WebMvcTest(controllers = CompetenciaController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class CompetenciaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GestorCompetencia gestorCompetencia;

    @Test
    void crearCompetencia_validaConFactores_responde201YReenviaLdap() throws Exception {
        CompetenciaAltaResponseDTO respuesta = new CompetenciaAltaResponseDTO(
                5L, "Liderazgo", "Capacidad de guiar equipos.",
                List.of(new FactorAltaResponseDTO(20L, "Delegación", "Asigna tareas con claridad.", 1)));
        when(gestorCompetencia.registrar(any(CompetenciaAltaRequestDTO.class), eq("JPEREZ")))
                .thenReturn(respuesta);

        mockMvc.perform(post("/competencias")
                        .with(user("JPEREZ").roles("CONSULTOR"))
                        .header("X-Usuario-Ldap", "JPEREZ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Liderazgo","descripcion":"Capacidad de guiar equipos.",
                                 "factores":[{"nombre":"Delegación","descripcion":"Asigna tareas con claridad."}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.factores[0].nroOrden").value(1));

        verify(gestorCompetencia).registrar(any(CompetenciaAltaRequestDTO.class), eq("JPEREZ"));
    }

    @Test
    void crearCompetencia_sinFactores_responde201() throws Exception {
        CompetenciaAltaResponseDTO respuesta = new CompetenciaAltaResponseDTO(
                6L, "Adaptabilidad", "Respuesta ante cambios.", List.of());
        when(gestorCompetencia.registrar(any(CompetenciaAltaRequestDTO.class), eq("JPEREZ")))
                .thenReturn(respuesta);

        mockMvc.perform(post("/competencias")
                        .with(user("JPEREZ").roles("CONSULTOR"))
                        .header("X-Usuario-Ldap", "JPEREZ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Adaptabilidad","descripcion":"Respuesta ante cambios.","factores":[]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.factores").isEmpty());
    }

    @Test
    void crearCompetencia_datosInvalidos_responde400SinInvocarGestor() throws Exception {
        mockMvc.perform(post("/competencias")
                        .with(user("JPEREZ").roles("CONSULTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"","descripcion":"","factores":[{"nombre":"","descripcion":""}]}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores").isArray());

        verifyNoInteractions(gestorCompetencia);
    }

    @Test
    void crearCompetencia_nombreDuplicado_responde409ConCodigo() throws Exception {
        when(gestorCompetencia.registrar(any(CompetenciaAltaRequestDTO.class), eq("JPEREZ")))
                .thenThrow(new ReglaNegocioException(
                        "COMPETENCIA_NOMBRE_DUPLICADO",
                        "Ya existe una competencia con ese nombre."));

        mockMvc.perform(post("/competencias")
                        .with(user("JPEREZ").roles("CONSULTOR"))
                        .header("X-Usuario-Ldap", "JPEREZ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Liderazgo","descripcion":"Desc.","factores":[]}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("COMPETENCIA_NOMBRE_DUPLICADO"));
    }

    @Test
    void crearCompetencia_sinAutenticacionORolCandidato_responden401Y403() throws Exception {
        String cuerpo = """
                {"nombre":"Liderazgo","descripcion":"Desc.","factores":[]}""";

        mockMvc.perform(post("/competencias")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Debe iniciar sesión para acceder a este recurso."));

        mockMvc.perform(post("/competencias")
                        .with(user("30123456").roles("CANDIDATO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cuerpo))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("No tiene permisos para acceder a este recurso."));

        verifyNoInteractions(gestorCompetencia);
    }
}
