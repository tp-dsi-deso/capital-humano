package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.dto.LoginConsultorRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginResponseDTO;
import com.sorbeterebanado.capital_humano.exception.CredencialesInvalidasException;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

/**
 * Gestor del login para consultores: busca al consultor por su usuario LDAP,
 * verifica la contraseña contra el hash BCrypt almacenado y devuelve los datos
 * de sesión. Los usuarios LDAP se normalizan a mayúsculas; la contraseña
 * distingue mayúsculas y minúsculas.
 */
@Service
public class GestorLoginConsultor {

    static final String PERFIL_CONSULTOR = "CONSULTOR";
    static final String MENSAJE_CREDENCIALES_INVALIDAS = "No se encontró ningún consultor con dichos datos";

    private final ConsultorDAO consultorDAO;
    private final PasswordEncoder passwordEncoder;

    /**
     * Crea el gestor con sus dependencias.
     *
     * @param consultorDAO    DAO de acceso a consultores.
     * @param passwordEncoder codificador utilizado para validar contraseñas BCrypt.
     */
    public GestorLoginConsultor(ConsultorDAO consultorDAO, PasswordEncoder passwordEncoder) {
        this.consultorDAO = consultorDAO;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Autentica a un consultor verificando su usuario LDAP y contraseña.
     *
     * @param request usuario y contraseña ya validados por Bean Validation.
     * @return datos del consultor autenticado, su perfil y su usuario LDAP.
     * @throws CredencialesInvalidasException si el usuario no existe o la contraseña no coincide.
     */
    public LoginResponseDTO autenticar(LoginConsultorRequestDTO request) {
        String usuario = request.usuario().strip().toUpperCase(Locale.ROOT);
        Consultor consultor = consultorDAO.buscarPorIdLdap(usuario);
        if (consultor == null
                || consultor.getPassword() == null
                || !passwordEncoder.matches(request.password(), consultor.getPassword())) {
            throw new CredencialesInvalidasException(MENSAJE_CREDENCIALES_INVALIDAS);
        }

        String nombreCompleto = consultor.getApellido() + ", " + consultor.getNombre();
        return new LoginResponseDTO(
                consultor.getId(),
                nombreCompleto,
                PERFIL_CONSULTOR,
                true,
                "Bienvenido/a, " + consultor.getNombre() + ".",
                null,
                consultor.getUsuarioIdLdap());
    }
}
