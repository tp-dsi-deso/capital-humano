package com.sorbeterebanado.capital_humano.controller;

import com.sorbeterebanado.capital_humano.config.SecurityConfig;
import com.sorbeterebanado.capital_humano.dto.EmpresaResponseDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoAltaRequestDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoAltaResponseDTO;
import com.sorbeterebanado.capital_humano.dto.PuestoCompetenciaAltaResponseDTO;
import com.sorbeterebanado.capital_humano.exception.GlobalExceptionHandler;
import com.sorbeterebanado.capital_humano.exception.ReglaNegocioException;
import com.sorbeterebanado.capital_humano.service.GestorPuesto;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas web de {@link PuestoController} con {@link SecurityConfig} y
 * {@link GlobalExceptionHandler} activos y {@link GestorPuesto} simulado.
 */
@WebMvcTest(controllers = PuestoController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class PuestoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GestorPuesto gestorPuesto;

    @Test
    void listarEmpresas_comoConsultor_responde200ConLista() throws Exception {
        when(gestorPuesto.listarEmpresas()).thenReturn(List.of(
                new EmpresaResponseDTO(1L, "Acme S.A."),
                new EmpresaResponseDTO(2L, "Globant")));

        mockMvc.perform(get("/puestos/empresas").with(user("JPEREZ").roles("CONSULTOR")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].nombre").value("Acme S.A."));
    }

    @Test
    void crearPuesto_validoConCompetencias_responde201YReenviaLdap() throws Exception {
        PuestoAltaResponseDTO respuesta = new PuestoAltaResponseDTO(
                10L, "Desarrollador Backend", "Servicios Java.",
                new EmpresaResponseDTO(1L, "Acme S.A."),
                List.of(new PuestoCompetenciaAltaResponseDTO(3L, "Trabajo en equipo", 7)));
        when(gestorPuesto.registrar(any(PuestoAltaRequestDTO.class), eq("JPEREZ")))
                .thenReturn(respuesta);

        mockMvc.perform(post("/puestos")
                        .with(user("JPEREZ").roles("CONSULTOR"))
                        .header("X-Usuario-Ldap", "JPEREZ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Desarrollador Backend","descripcion":"Servicios Java.","empresaId":1,
                                 "competencias":[{"competenciaId":3,"puntajeMinimo":7}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.competencias[0].puntajeMinimo").value(7));

        verify(gestorPuesto).registrar(any(PuestoAltaRequestDTO.class), eq("JPEREZ"));
    }

    @Test
    void crearPuesto_sinCompetencias_responde201() throws Exception {
        PuestoAltaResponseDTO respuesta = new PuestoAltaResponseDTO(
                11L, "Analista QA", "Pruebas funcionales.",
                new EmpresaResponseDTO(1L, "Acme S.A."), List.of());
        when(gestorPuesto.registrar(any(PuestoAltaRequestDTO.class), eq("JPEREZ")))
                .thenReturn(respuesta);

        mockMvc.perform(post("/puestos")
                        .with(user("JPEREZ").roles("CONSULTOR"))
                        .header("X-Usuario-Ldap", "JPEREZ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Analista QA","descripcion":"Pruebas funcionales.","empresaId":1,"competencias":[]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.competencias").isEmpty());
    }

    @Test
    void crearPuesto_datosInvalidos_responde400SinInvocarGestor() throws Exception {
        mockMvc.perform(post("/puestos")
                        .with(user("JPEREZ").roles("CONSULTOR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"","descripcion":"","empresaId":null,
                                 "competencias":[{"competenciaId":1,"puntajeMinimo":11}]}"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores").isArray());

        verifyNoInteractions(gestorPuesto);
    }

    @Test
    void crearPuesto_nombreDuplicado_responde409ConCodigo() throws Exception {
        when(gestorPuesto.registrar(any(PuestoAltaRequestDTO.class), eq("JPEREZ")))
                .thenThrow(new ReglaNegocioException(
                        "PUESTO_NOMBRE_DUPLICADO",
                        "Ya existe un puesto con ese nombre en la empresa seleccionada."));

        mockMvc.perform(post("/puestos")
                        .with(user("JPEREZ").roles("CONSULTOR"))
                        .header("X-Usuario-Ldap", "JPEREZ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Analista QA","descripcion":"Pruebas.","empresaId":1,"competencias":[]}"""))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("PUESTO_NOMBRE_DUPLICADO"));
    }

    @Test
    void rutasPuestos_sinAutenticacionORolCandidato_responden401Y403() throws Exception {
        mockMvc.perform(get("/puestos/empresas"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Debe iniciar sesión para acceder a este recurso."));

        mockMvc.perform(post("/puestos")
                        .with(user("30123456").roles("CANDIDATO"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Analista","descripcion":"Desc.","empresaId":1,"competencias":[]}"""))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value("No tiene permisos para acceder a este recurso."));

        verifyNoInteractions(gestorPuesto);
    }
}
