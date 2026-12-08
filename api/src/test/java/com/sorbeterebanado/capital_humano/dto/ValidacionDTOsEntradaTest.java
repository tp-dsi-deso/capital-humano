package com.sorbeterebanado.capital_humano.dto;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifica las reglas de Bean Validation de todos los DTOs que recibe la API.
 */
class ValidacionDTOsEntradaTest {

    private static Validator validator;

    @BeforeAll
    static void crearValidator() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    private static List<String> mensajes(Object dto) {
        return validator.validate(dto).stream().map(ConstraintViolation::getMessage).sorted().toList();
    }

    private static OpcionPonderadaDTO opcion(int orden, int ponderacion) {
        return new OpcionPonderadaDTO(orden, "Opción " + orden, ponderacion);
    }

    // ---------------------------------------------------------- login consultor

    @Test
    void loginConsultor_datosValidos_noTieneErrores() {
        assertThat(mensajes(new LoginConsultorRequestDTO("JPEREZ", "Pass5678"))).isEmpty();
    }

    @Test
    void loginConsultor_camposVacios_informaCadaCampo() {
        assertThat(mensajes(new LoginConsultorRequestDTO(" ", null)))
                .containsExactly("El usuario es obligatorio.", "La contraseña es obligatoria.");
    }

    @Test
    void loginConsultor_longitudesExcedidas_informaLimites() {
        assertThat(mensajes(new LoginConsultorRequestDTO("A".repeat(16), "B".repeat(21))))
                .containsExactly("El usuario no puede superar los 15 caracteres.",
                        "La contraseña no puede superar los 20 caracteres.");
    }

    // --------------------------------------------------------- login candidato

    @Test
    void loginCandidato_datosValidos_noTieneErrores() {
        assertThat(mensajes(new LoginCandidatoRequestDTO("DNI", "30123456", "AB12CD34"))).isEmpty();
    }

    @Test
    void loginCandidato_camposVacios_informaCadaCampo() {
        assertThat(mensajes(new LoginCandidatoRequestDTO("", "", null))).containsExactly(
                "El número de documento es obligatorio.",
                "El tipo de documento es obligatorio.",
                "La clave de ingreso es obligatoria.");
    }

    @Test
    void loginCandidato_documentoConSimbolos_esRechazado() {
        assertThat(mensajes(new LoginCandidatoRequestDTO("DNI", "30.123.456", "AB12CD34")))
                .containsExactly("El número de documento solo puede contener letras y números.");
    }

    @Test
    void loginCandidato_claveConLongitudOCaracteresInvalidos_esRechazada() {
        assertThat(mensajes(new LoginCandidatoRequestDTO("DNI", "30123456", "AB12")))
                .containsExactly("La clave de ingreso debe tener 8 caracteres alfanuméricos.");
        assertThat(mensajes(new LoginCandidatoRequestDTO("DNI", "30123456", "AB12CD3!")))
                .containsExactly("La clave de ingreso debe tener 8 caracteres alfanuméricos.");
    }

    @Test
    void loginCandidato_tipoYNumeroDemasiadoLargos_informaLimites() {
        assertThat(mensajes(new LoginCandidatoRequestDTO("T".repeat(21), "1".repeat(21), "AB12CD34")))
                .containsExactly("El número de documento no puede superar los 20 caracteres.",
                        "El tipo de documento no puede superar los 20 caracteres.");
    }

    // ------------------------------------------------------------- respuesta

    @Test
    void respuesta_datosValidos_noTieneErrores() {
        assertThat(mensajes(new RespuestaDTO(10L, 31L))).isEmpty();
    }

    @Test
    void respuesta_idsNulos_informaCadaCampo() {
        assertThat(mensajes(new RespuestaDTO(null, null))).containsExactly(
                "Cada respuesta debe indicar la opción elegida.",
                "Cada respuesta debe indicar la pregunta.");
    }

    @Test
    void respuesta_idsNoPositivos_sonRechazados() {
        assertThat(mensajes(new RespuestaDTO(0L, -1L))).containsExactly(
                "El código de la opción debe ser mayor a cero.",
                "El código de la pregunta debe ser mayor a cero.");
    }

    // ------------------------------------------------------------- evaluación

    @Test
    void evaluacionAlta_datosValidos_noTieneErrores() {
        assertThat(mensajes(new EvaluacionAltaDTO(1L, List.of(1L, 2L)))).isEmpty();
    }

    @Test
    void evaluacionAlta_sinPuestoNiCandidatos_informaAmbosErrores() {
        assertThat(mensajes(new EvaluacionAltaDTO(null, List.of()))).containsExactly(
                "Debe seleccionar al menos un candidato para evaluar.",
                "Debe seleccionar un puesto válido.");
    }

    @Test
    void evaluacionAlta_candidatoConCodigoInvalido_esRechazado() {
        assertThat(mensajes(new EvaluacionAltaDTO(1L, List.of(1L, 0L))))
                .containsExactly("Todos los códigos de candidato deben ser mayores a cero.");
    }

    // ---------------------------------------------------------------- pregunta

    @Test
    void preguntaAlta_datosValidos_noTieneErrores() {
        assertThat(mensajes(new PreguntaAltaDTO(1L, "Nombre", "Enunciado", null,
                List.of(opcion(1, 4), opcion(2, 6))))).isEmpty();
    }

    @Test
    void preguntaAlta_datosInvalidos_informaTodosLosErrores() {
        assertThat(mensajes(new PreguntaAltaDTO(null, " ", "", "x".repeat(1001), null))).containsExactly(
                "Debe seleccionar un factor válido.",
                "El enunciado de la pregunta es obligatorio.",
                "El nombre de la pregunta es obligatorio.",
                "La descripción de la pregunta no puede superar los 1000 caracteres.",
                "La pregunta debe tener al menos dos opciones.");
    }

    @Test
    void preguntaAlta_opcionesInvalidasAnidadas_seValidanEnCascada() {
        List<String> errores = mensajes(new PreguntaAltaDTO(1L, "Nombre", "Enunciado", null,
                Arrays.asList(opcion(1, 11), null)));

        assertThat(errores).contains("Las ponderaciones deben estar entre 0 y 10.", "Existe una opción sin datos.");
    }

    @Test
    void preguntaModificacion_conUnaSolaOpcion_esRechazada() {
        assertThat(mensajes(new PreguntaModificacionDTO("Nombre", "Enunciado", null, List.of(opcion(1, 10)))))
                .containsExactly("La pregunta debe tener al menos dos opciones.");
    }

    @Test
    void preguntaModificacion_datosValidos_noTieneErrores() {
        assertThat(mensajes(new PreguntaModificacionDTO("Nombre", "Enunciado", "Desc",
                List.of(opcion(1, 5), opcion(2, 5))))).isEmpty();
    }

    // ------------------------------------------------------------------ opción

    @Test
    void opcionPonderada_valoresFueraDeRango_sonRechazados() {
        assertThat(mensajes(new OpcionPonderadaDTO(0, " ", -1))).containsExactly(
                "El orden de las opciones debe ser mayor a cero.",
                "Las ponderaciones deben estar entre 0 y 10.",
                "Todas las opciones deben tener una descripción.");
    }

    @Test
    void opcionPonderada_camposNulos_informaCadaCampo() {
        assertThat(mensajes(new OpcionPonderadaDTO(null, null, null))).containsExactly(
                "El orden de cada opción es obligatorio.",
                "Todas las opciones deben tener una descripción.",
                "Todas las opciones deben tener una ponderación.");
    }
}
