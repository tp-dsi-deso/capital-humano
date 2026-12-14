package com.sorbeterebanado.capital_humano.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

class AuthExceptionHandlerTest {

    @Test
    void credencialesInvalidas_respondeUnauthorizedConElMensaje() {
        ProblemDetail problema = new GlobalExceptionHandler()
                .manejarCredencialesInvalidas(new CredencialesInvalidasException("Usuario o contraseña incorrectos."));

        assertThat(problema.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED.value());
        assertThat(problema.getDetail()).isEqualTo("Usuario o contraseña incorrectos.");
    }
}
