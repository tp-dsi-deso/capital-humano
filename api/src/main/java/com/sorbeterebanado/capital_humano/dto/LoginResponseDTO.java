package com.sorbeterebanado.capital_humano.dto;

/**
 * Resultado de una autenticación exitosa.
 *
 * @param idUsuario      id del consultor o número del candidato.
 * @param nombreCompleto "Apellido, Nombre" del usuario autenticado.
 * @param permisos       perfil del usuario: CONSULTOR o CANDIDATO.
 * @param exito          siempre {@code true}; un login fallido responde 401.
 * @param mensaje        texto de bienvenida para mostrar al usuario.
 * @param cuestionarioId cuestionario al que puede acceder el candidato;
 *                       {@code null} para consultores.
 * @param usuarioIdLdap  identificador LDAP del consultor autenticado;
 *                       {@code null} para candidatos.
 */
public record LoginResponseDTO(
        Long idUsuario,
        String nombreCompleto,
        String permisos,
        boolean exito,
        String mensaje,
        Long cuestionarioId,
        String usuarioIdLdap) {
}
