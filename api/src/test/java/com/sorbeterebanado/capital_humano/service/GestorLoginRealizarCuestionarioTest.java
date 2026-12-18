package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.domain.EstadoCuestionario;
import com.sorbeterebanado.capital_humano.dto.LoginCandidatoRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginResponseDTO;
import com.sorbeterebanado.capital_humano.exception.CredencialesInvalidasException;
import com.sorbeterebanado.capital_humano.repository.dao.CuestionarioDAO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GestorLoginRealizarCuestionarioTest {

    @Mock
    private CuestionarioDAO cuestionarioDAO;

    @InjectMocks
    private GestorLoginRealizarCuestionario gestor;

    private Cuestionario cuestionario(EstadoCuestionario estado) {
        Candidato candidato = Candidato.builder().nro(4L).apellido("Fernández").nombre("Lucas")
                .tipoDoc("DNI").nroDoc("30123456").build();
        return Cuestionario.builder().id(7L).claveIngreso("NP34QR56").estado(estado).candidato(candidato).build();
    }

    @Test
    void autenticar_credencialesValidas_devuelveElCandidatoYSuCuestionario() {
        when(cuestionarioDAO.buscarPorCredenciales("DNI", "30123456", "NP34QR56"))
                .thenReturn(cuestionario(EstadoCuestionario.ACTIVO));

        LoginResponseDTO respuesta = gestor
                .autenticar(new LoginCandidatoRequestDTO("DNI", "30123456", "NP34QR56"));

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.idUsuario()).isEqualTo(4L);
        assertThat(respuesta.nombreCompleto()).isEqualTo("Fernández, Lucas");
        assertThat(respuesta.permisos()).isEqualTo("CANDIDATO");
        assertThat(respuesta.cuestionarioId()).isEqualTo(7L);
        assertThat(respuesta.usuarioIdLdap()).isNull();
        assertThat(respuesta.mensaje()).contains("Lucas");
    }

    @Test
    void autenticar_datosConEspaciosYClaveEnMinusculas_seNormalizan() {
        when(cuestionarioDAO.buscarPorCredenciales("DNI", "30123456", "NP34QR56"))
                .thenReturn(cuestionario(EstadoCuestionario.EN_PROCESO));

        LoginResponseDTO respuesta = gestor
                .autenticar(new LoginCandidatoRequestDTO(" DNI ", " 30123456 ", " np34qr56 "));

        assertThat(respuesta.cuestionarioId()).isEqualTo(7L);
    }

    @Test
    void autenticar_cuestionarioCerradoOVencido_permiteIngresoParaDerivarACU26() {
        when(cuestionarioDAO.buscarPorCredenciales("DNI", "30123456", "NP34QR56"))
                .thenReturn(cuestionario(EstadoCuestionario.SIN_CONTESTAR));

        LoginResponseDTO respuesta = gestor
                .autenticar(new LoginCandidatoRequestDTO("DNI", "30123456", "NP34QR56"));

        assertThat(respuesta.exito()).isTrue();
        assertThat(respuesta.cuestionarioId()).isEqualTo(7L);
        assertThat(respuesta.permisos()).isEqualTo("CANDIDATO");
    }

    @Test
    void autenticar_credencialesInexistentes_lanzaCredencialesInvalidas() {
        when(cuestionarioDAO.buscarPorCredenciales("DNI", "30123456", "ZZ99ZZ99"))
                .thenReturn(null);

        assertThatThrownBy(() -> gestor
                .autenticar(new LoginCandidatoRequestDTO("DNI", "30123456", "ZZ99ZZ99")))
                .isInstanceOf(CredencialesInvalidasException.class)
                .hasMessage("No se encontró ningún candidato con dichos datos");
    }
}
