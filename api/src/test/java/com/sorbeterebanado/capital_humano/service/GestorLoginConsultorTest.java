package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.dto.LoginConsultorRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginResponseDTO;
import com.sorbeterebanado.capital_humano.exception.CredencialesInvalidasException;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GestorLoginConsultorTest {

    @Mock
    private ConsultorDAO consultorDAO;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private GestorLoginConsultor gestor;

    @BeforeEach
    void setUp() {
        gestor = new GestorLoginConsultor(consultorDAO, passwordEncoder);
    }

    private Consultor consultor(String rol, String passwordPlano) {
        return Consultor.builder().id(2L).nombre("Juan").apellido("Pérez")
                .usuarioIdLdap("JPEREZ").password(passwordEncoder.encode(passwordPlano)).rol(rol).build();
    }

    @Test
    void autenticar_consultorValido_devuelveSusDatosConPerfilConsultorYUsuarioLdap() {
        when(consultorDAO.buscarPorIdLdap("JPEREZ")).thenReturn(consultor("CONSULTOR", "Pass5678"));

        LoginResponseDTO respuesta = gestor.autenticar(new LoginConsultorRequestDTO("JPEREZ", "Pass5678"));

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.idUsuario()).isEqualTo(2L);
        assertThat(respuesta.nombreCompleto()).isEqualTo("Pérez, Juan");
        assertThat(respuesta.permisos()).isEqualTo("CONSULTOR");
        assertThat(respuesta.cuestionarioId()).isNull();
        assertThat(respuesta.usuarioIdLdap()).isEqualTo("JPEREZ");
        assertThat(respuesta.mensaje()).contains("Juan");
    }

    @Test
    void autenticar_usuarioEnMinusculasYConEspacios_seNormalizaAMayusculas() {
        when(consultorDAO.buscarPorIdLdap("JPEREZ")).thenReturn(consultor("CONSULTOR", " Pass5678"));

        LoginResponseDTO respuesta = gestor.autenticar(new LoginConsultorRequestDTO("  jperez ", " Pass5678"));

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.usuarioIdLdap()).isEqualTo("JPEREZ");
    }

    @Test
    void autenticar_consultorSinRol_devuelvePerfilConsultor() {
        when(consultorDAO.buscarPorIdLdap("JPEREZ")).thenReturn(consultor(null, "Pass5678"));

        assertThat(gestor.autenticar(new LoginConsultorRequestDTO("JPEREZ", "Pass5678")).permisos())
                .isEqualTo("CONSULTOR");
    }

    @Test
    void autenticar_usuarioInexistente_lanzaCredencialesInvalidas() {
        when(consultorDAO.buscarPorIdLdap("NOEXISTE")).thenReturn(null);

        assertThatThrownBy(() -> gestor.autenticar(new LoginConsultorRequestDTO("NOEXISTE", "Pass5678")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("No se encontró ningún consultor con dichos datos");
    }

    @Test
    void autenticar_passwordIncorrecto_lanzaCredencialesInvalidas() {
        when(consultorDAO.buscarPorIdLdap("JPEREZ")).thenReturn(consultor("CONSULTOR", "Pass5678"));

        assertThatThrownBy(() -> gestor.autenticar(new LoginConsultorRequestDTO("JPEREZ", "pass5678")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("No se encontró ningún consultor con dichos datos");
    }
}
