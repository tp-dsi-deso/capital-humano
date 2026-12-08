package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Consultor;
import com.sorbeterebanado.capital_humano.dto.LoginConsultorRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginResponseDTO;
import com.sorbeterebanado.capital_humano.exception.CredencialesInvalidasException;
import com.sorbeterebanado.capital_humano.repository.dao.ConsultorDAO;
import com.sorbeterebanado.capital_humano.security.JwtService;
import com.sorbeterebanado.capital_humano.security.TokenEmitido;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Gestor del CU 01 para consultores: valida usuario y contraseña y emite el
 * token de sesión. Los usuarios LDAP se guardan en mayúsculas, por lo que el
 * ingreso no distingue mayúsculas en el usuario (sí en la contraseña).
 */
@Service
public class GestorLoginConsultor {

    static final String PERFIL_ADMIN = "ADMIN";
    static final String PERFIL_CONSULTOR = "CONSULTOR";
    static final String MENSAJE_CREDENCIALES_INVALIDAS = "Usuario o contraseña incorrectos.";

    private final ConsultorDAO consultorDAO;
    private final JwtService jwtService;

    public GestorLoginConsultor(ConsultorDAO consultorDAO, JwtService jwtService) {
        this.consultorDAO = consultorDAO;
        this.jwtService = jwtService;
    }

    /**
     * Autentica a un consultor.
     *
     * @param request usuario y contraseña ya validados por Bean Validation.
     * @return datos del consultor y su token de sesión.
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
        // Un ADMIN también es consultor: puede hacer todo lo que hace un consultor.
        List<String> perfiles = esAdmin ? List.of(PERFIL_CONSULTOR, PERFIL_ADMIN) : List.of(PERFIL_CONSULTOR);

        TokenEmitido token = jwtService.emitir(consultor.getUsuarioIdLdap(), consultor.getId(), perfiles, null);
        String nombreCompleto = consultor.getApellido() + ", " + consultor.getNombre();
        return new LoginResponseDTO(
                consultor.getId(),
                nombreCompleto,
                esAdmin ? PERFIL_ADMIN : PERFIL_CONSULTOR,
                true,
                "Bienvenido/a, " + consultor.getNombre() + ".",
                token.valor(),
                token.expiraEnSegundos(),
                null);
    }
}
