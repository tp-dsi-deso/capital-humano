package com.sorbeterebanado.capital_humano.service;

import com.sorbeterebanado.capital_humano.domain.Candidato;
import com.sorbeterebanado.capital_humano.domain.Cuestionario;
import com.sorbeterebanado.capital_humano.dto.LoginCandidatoRequestDTO;
import com.sorbeterebanado.capital_humano.dto.LoginResponseDTO;
import com.sorbeterebanado.capital_humano.exception.CredencialesInvalidasException;
import com.sorbeterebanado.capital_humano.repository.dao.CuestionarioDAO;
import com.sorbeterebanado.capital_humano.security.JwtService;
import com.sorbeterebanado.capital_humano.security.TokenEmitido;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Gestor del CU 01 para candidatos: valida documento y clave de ingreso contra
 * un cuestionario ACTIVO o EN_PROCESO y emite un token que solo habilita ese
 * cuestionario. Las claves se generan en mayúsculas, por lo que el ingreso no
 * distingue mayúsculas.
 */
@Service
public class GestorLoginRealizarCuestionario {

    static final String PERFIL_CANDIDATO = "CANDIDATO";
    static final String MENSAJE_CREDENCIALES_INVALIDAS = "Los datos ingresados son incorrectos o el cuestionario ya no está disponible.";

    private final CuestionarioDAO cuestionarioDAO;
    private final JwtService jwtService;

    public GestorLoginRealizarCuestionario(CuestionarioDAO cuestionarioDAO, JwtService jwtService) {
        this.cuestionarioDAO = cuestionarioDAO;
        this.jwtService = jwtService;
    }

    /**
     * Autentica a un candidato y devuelve el cuestionario que puede realizar.
     *
     * @param request tipo y número de documento y clave, ya validados por Bean
     *                Validation.
     * @return datos del candidato, token de sesión e id del cuestionario.
     * @throws CredencialesInvalidasException si el documento y la clave no
     *                                        corresponden a un cuestionario
     *                                        abierto.
     */
    public LoginResponseDTO autenticar(LoginCandidatoRequestDTO request) {
        Cuestionario cuestionario = cuestionarioDAO.buscarActivoOEnProcesoPorCredenciales(
                request.tipoDocumento().strip(),
                request.nroDocumento().strip(),
                request.clave().strip().toUpperCase(Locale.ROOT));
        if (cuestionario == null) {
            throw new CredencialesInvalidasException(MENSAJE_CREDENCIALES_INVALIDAS);
        }

        Candidato candidato = cuestionario.getCandidato();
        TokenEmitido token = jwtService.emitir(
                "candidato-" + candidato.getId(),
                candidato.getId(),
                List.of(PERFIL_CANDIDATO),
                cuestionario.getId());
        return new LoginResponseDTO(
                candidato.getId(),
                candidato.getApellido() + ", " + candidato.getNombre(),
                PERFIL_CANDIDATO,
                true,
                "Bienvenido/a, " + candidato.getNombre() + ".",
                token.valor(),
                token.expiraEnSegundos(),
                cuestionario.getId());
    }
}
