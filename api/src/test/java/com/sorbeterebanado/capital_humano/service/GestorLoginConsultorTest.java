package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.dto.LoginConsultorRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginResponseDTO;
import com.sorbeterebanado.capital_humano.exception.CredencialesInvalidasException;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GestorLoginConsultorTest {

    @Mock
    private ConsultorDAO consultorDAO;

    @InjectMocks
    private GestorLoginConsultor gestor;

    private Consultor consultor(String rol) {
        return Consultor.builder().id(2L).nombre("Juan").apellido("Pérez")
                .usuarioIdLdap("JPEREZ").password("Pass5678").rol(rol).build();
    }

    @Test
    void autenticar_consultorValido_devuelveSusDatosConPerfilConsultor() {
        when(consultorDAO.buscarPorCredenciales("JPEREZ", "Pass5678")).thenReturn(consultor("CONSULTOR"));

        LoginResponseDTO respuesta = gestor.autenticar(new LoginConsultorRequestDTO("JPEREZ", "Pass5678"));

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.idUsuario()).isEqualTo(2L);
        assertThat(respuesta.nombreCompleto()).isEqualTo("Pérez, Juan");
        assertThat(respuesta.permisos()).isEqualTo("CONSULTOR");
        assertThat(respuesta.cuestionarioId()).isNull();
        assertThat(respuesta.mensaje()).contains("Juan");
    }

    @Test
    void autenticar_usuarioEnMinusculasYConEspacios_seNormalizaAMayusculas() {
        when(consultorDAO.buscarPorCredenciales("JPEREZ", " Pass5678")).thenReturn(consultor("CONSULTOR"));

        LoginResponseDTO respuesta = gestor.autenticar(new LoginConsultorRequestDTO("  jperez ", " Pass5678"));

        assertThat(respuesta.exito()).isTrue();
    }

    @Test
    void autenticar_consultorAdmin_tienePerfilAdmin() {
        Consultor admin = Consultor.builder().id(1L).nombre("Mariana").apellido("González")
                .usuarioIdLdap("MGONZALEZ").password("Pass1234").rol("ADMIN").build();
        when(consultorDAO.buscarPorCredenciales("MGONZALEZ", "Pass1234")).thenReturn(admin);

        LoginResponseDTO respuesta = gestor.autenticar(new LoginConsultorRequestDTO("MGONZALEZ", "Pass1234"));

        assertThat(respuesta.permisos()).isEqualTo("ADMIN");
        assertThat(respuesta.nombreCompleto()).isEqualTo("González, Mariana");
    }

    @Test
    void autenticar_consultorSinRol_seTrataComoConsultor() {
        when(consultorDAO.buscarPorCredenciales("JPEREZ", "Pass5678")).thenReturn(consultor(null));

        assertThat(gestor.autenticar(new LoginConsultorRequestDTO("JPEREZ", "Pass5678")).permisos())
                .isEqualTo("CONSULTOR");
    }

    @Test
    void autenticar_credencialesIncorrectas_lanzaCredencialesInvalidas() {
        when(consultorDAO.buscarPorCredenciales("JPEREZ", "mala")).thenReturn(null);

        assertThatThrownBy(() -> gestor.autenticar(new LoginConsultorRequestDTO("JPEREZ", "mala")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("Usuario o contraseña incorrectos.");
    }
}
