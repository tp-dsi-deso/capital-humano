package com.sorbeterebanado.capital_humano.dto;

/**
 * Resultado de una autenticación exitosa. Incluye el token JWT que el cliente
 * debe enviar en el encabezado {@code Authorization: Bearer <token>}.
 *
 * @param idUsuario        id del consultor o del candidato.
 * @param nombreCompleto   "Apellido, Nombre" del usuario autenticado.
 * @param permisos         perfil del usuario: ADMIN, CONSULTOR o CANDIDATO.
 * @param exito            siempre {@code true}; un login fallido responde 401.
 * @param mensaje          texto de bienvenida para mostrar al usuario.
 * @param token            JWT firmado.
 * @param expiraEnSegundos vigencia del token en segundos.
 * @param cuestionarioId   cuestionario al que puede acceder el candidato;
 *                         {@code null} para consultores.
 */
public record LoginResponseDTO(
        Long idUsuario,
        String nombreCompleto,
        String permisos,
        boolean exito,
        String mensaje,
        String token,
        long expiraEnSegundos,
        Long cuestionarioId) {
}
