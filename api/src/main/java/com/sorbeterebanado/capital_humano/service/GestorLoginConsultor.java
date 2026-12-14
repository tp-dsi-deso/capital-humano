package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.dto.LoginConsultorRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginResponseDTO;
import com.sorbeterebanado.capital_humano.exception.CredencialesInvalidasException;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Gestor del CU 01 para consultores: valida usuario y contraseña y devuelve
 * los datos del consultor autenticado. Los usuarios LDAP se guardan en
 * mayúsculas, por lo que el ingreso no distingue mayúsculas en el usuario
 * (sí en la contraseña).
 */
@Service
public class GestorLoginConsultor {

    static final String PERFIL_ADMIN = "ADMIN";
    static final String PERFIL_CONSULTOR = "CONSULTOR";
    static final String MENSAJE_CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos.";

    private final ConsultorDAO consultorDAO;

    public GestorLoginConsultor(ConsultorDAO consultorDAO) {
        this.consultorDAO = consultorDAO;
    }

    /**
     * Autentica a un consultor.
     *
     * @param request usuario y contraseña ya validados por Bean Validation.
     * @return datos del consultor autenticado y su perfil.
     * @throws CredencialesInvalidasException si el usuario o la contraseña no
     *                                        coinciden.
     */
    public LoginResponseDTO autenticar(LoginConsultorRequestDTO request) {
        String usuario = request.usuario().strip().toUpperCase(Locale.ROOT);
        Consultor consultor = consultorDAO.buscarPorCredenciales(usuario, request.password());
        if (consultor == null) {
            throw new CredencialesInvalidasException(MENSAJE_CREDENCIALES_INVALIDAS);
        }

        boolean esAdmin = PERFIL_ADMIN.equalsIgnoreCase(consultor.getRol());
        String nombreCompleto = consultor.getApellido() + ", " + consultor.getNombre();
        return new LoginResponseDTO(
                consultor.getId(),
                nombreCompleto,
                esAdmin ? PERFIL_ADMIN : PERFIL_CONSULTOR,
                true,
                "Bienvenido/a, " + consultor.getNombre() + ".",
                null);
    }
}
