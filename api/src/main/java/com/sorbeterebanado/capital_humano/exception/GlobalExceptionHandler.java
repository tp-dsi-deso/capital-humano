package com.sorbeterebanado.capital_humano.exception;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

/**
 * Traduce las excepciones de negocio y de entrada a respuestas HTTP en formato
 * ProblemDetail: 400 para datos inválidos, 401 para credenciales incorrectas,
 * 403 para cuestionarios cerrados,
 * 404 para recursos inexistentes, 409 para reglas de negocio o estados
 * inválidos, 500 para errores internos inesperados y 502 para errores
 * del servicio externo de inteligencia artificial.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail manejarBeanValidation(MethodArgumentNotValidException ex) {
        List<String> errores = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getDefaultMessage() != null ? error.getDefaultMessage() : error.getField())
                .toList();
        String detalle = errores.isEmpty() ? "Los datos enviados son inválidos." : errores.getFirst();
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle);
        problema.setProperty("errores", errores);
        return problema;
    }

    @ExceptionHandler({ HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class })
    public ProblemDetail manejarFormatoInvalido(Exception ex) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST,
                "El formato de los datos enviados no es válido.");
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ProblemDetail manejarNoEncontrado(RecursoNoEncontradoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CuestionarioNoEncontradoException.class)
    public ProblemDetail manejarCuestionarioNoEncontrado(CuestionarioNoEncontradoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(CuestionarioCerradoException.class)
    public ProblemDetail manejarCuestionarioCerrado(CuestionarioCerradoException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, ex.getMessage());
        if (ex.getCierre() != null) {
            problema.setProperty("codigo", ex.getCierre().motivo().name());
            problema.setProperty("cierre", ex.getCierre());
        }
        return problema;
    }

    @ExceptionHandler(BloqueInvalidoException.class)
    public ProblemDetail manejarBloqueInvalido(BloqueInvalidoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(EstadoCuestionarioInvalidoException.class)
    public ProblemDetail manejarEstadoCuestionarioInvalido(EstadoCuestionarioInvalidoException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(ReglaNegocioException.class)
    public ProblemDetail manejarReglaNegocio(ReglaNegocioException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problema.setProperty("codigo", ex.getCodigo());
        problema.setProperty("detalles", ex.getDetalles());
        return problema;
    }

    @ExceptionHandler(ValidacionNegocioException.class)
    public ProblemDetail manejarValidacion(ValidacionNegocioException ex) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problema.setProperty("errores", ex.getErrores());
        return problema;
    }

    @ExceptionHandler(CredencialesInvalidasException.class)
    public ProblemDetail manejarCredencialesInvalidas(CredencialesInvalidasException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, ex.getMessage());
    }

    /**
     * Traduce accesos denegados por falta de permisos o rol insuficiente a 403 Forbidden.
     *
     * @param ex excepción lanzada por Spring Security al denegar autorización.
     * @return detalle del error en formato ProblemDetail.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail manejarAccesoDenegado(AccessDeniedException ex) {
        String detalle = (ex.getMessage() != null && !ex.getMessage().isBlank())
                ? ex.getMessage()
                : "No tiene permisos para acceder a este recurso.";
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, detalle);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail manejarViolacionRestricciones(ConstraintViolationException ex) {
        List<String> errores = ex.getConstraintViolations().stream()
                .map(violacion -> violacion.getMessage())
                .sorted()
                .toList();
        String detalle = errores.isEmpty() ? "Los datos enviados son inválidos." : errores.getFirst();
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle);
        problema.setProperty("errores", errores);
        return problema;
    }

    /**
     * Gestiona los errores producidos durante la generación de preguntas
     * mediante inteligencia artificial.
     *
     * @param ex excepción producida durante la generación.
     * @return detalle del error del servicio externo.
     */
    @ExceptionHandler(ServicioIAException.class)
    public ProblemDetail manejarErrorServicioIA(ServicioIAException ex) {

        ProblemDetail problema = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_GATEWAY,
                ex.getMessage());

        problema.setProperty("codigo", "ERROR_GENERACION_IA");

        return problema;
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail manejarErrorInesperado(Exception ex) {
        if (ex instanceof ErrorResponse errorResponse) {
            return errorResponse.getBody();
        }
        log.error("Error interno no controlado", ex);
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocurrió un error interno inesperado. Intente nuevamente.");
    }
}