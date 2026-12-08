package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Credenciales de un candidato para ingresar a su cuestionario (CU 01):
 * documento y clave de ingreso recibida al ser evaluado.
 */
public record LoginCandidatoRequestDTO(
        @NotBlank(message = "El tipo de documento es obligatorio.") @Size(max = 20, message = "El tipo de documento no puede superar los 20 caracteres.") String tipoDocumento,

        @NotBlank(message = "El número de documento es obligatorio.") @Size(max = 20, message = "El número de documento no puede superar los 20 caracteres.") @Pattern(regexp = "^[A-Za-z0-9]*$", message = "El número de documento solo puede contener letras y números.") String nroDocumento,

        @NotBlank(message = "La clave de ingreso es obligatoria.") @Pattern(regexp = "^[A-Za-z0-9]{8}$", message = "La clave de ingreso debe tener 8 caracteres alfanuméricos.") String clave) {
}
