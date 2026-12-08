package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Credenciales de un consultor para iniciar sesión (CU 01).
 */
public record LoginConsultorRequestDTO(
        @NotBlank(message = "El usuario es obligatorio.") @Size(max = 15, message = "El usuario no puede superar los 15 caracteres.") String usuario,

        @NotBlank(message = "La contraseña es obligatoria.") @Size(max = 20, message = "La contraseña no puede superar los 20 caracteres.") String password) {
}
