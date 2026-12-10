package bookstore.comun.errores;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.validation.method.ParameterErrors;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import tools.jackson.core.JacksonException;

/**
 * Errores como {@code application/problem+json} (D08, constitución V): título y detalle en español, sin
 * trazas ni datos internos, y la lista {@code errores[{campo, mensaje}]} cuando falla un parámetro.
 */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ManejadorErrores.class);
    private static final String NO_VALIDOS = "Parámetros no válidos";

    @ExceptionHandler(RecursoNoEncontrado.class)
    ProblemDetail noEncontrado(RecursoNoEncontrado e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
        problema.setTitle(e.titulo());
        return problema;
    }

    @ExceptionHandler(Conflicto.class)
    ProblemDetail conflicto(Conflicto e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, e.getMessage());
        problema.setTitle(e.titulo());
        return problema;
    }

    @ExceptionHandler(CredencialesIncorrectas.class)
    ProblemDetail credencialesIncorrectas(CredencialesIncorrectas e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
        problema.setTitle("Usuario o contraseña incorrectos");
        return problema;
    }

    @ExceptionHandler(SesionNecesaria.class)
    ProblemDetail sesionNecesaria(SesionNecesaria e) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, e.getMessage());
        problema.setTitle("Inicia sesión para continuar");
        return problema;
    }

    @ExceptionHandler(ParametroNoValido.class)
    ProblemDetail parametroNoValido(ParametroNoValido e) {
        return noValidos(List.of(error(e.campo(), e.getMessage())));
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inesperado(Exception e) {
        LOG.error("Error no controlado", e);
        ProblemDetail problema = ProblemDetail.forStatus(HttpStatus.INTERNAL_SERVER_ERROR);
        problema.setTitle("Error interno");
        problema.setDetail("No se ha podido completar la petición. Inténtalo de nuevo más tarde.");
        return problema;
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        // Un cuerpo validado (@Valid) informa de sus campos; un parámetro suelto, de su nombre.
        List<Map<String, String>> errores = e.getParameterValidationResults().stream()
                .flatMap(r -> r instanceof ParameterErrors cuerpo
                        ? cuerpo.getFieldErrors().stream().map(err -> error(err.getField(), err.getDefaultMessage()))
                        : r.getResolvableErrors().stream()
                                .map(err -> error(r.getMethodParameter().getParameterName(), err.getDefaultMessage())))
                .toList();
        return ResponseEntity.badRequest().body(noValidos(errores));
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        String campo = e instanceof MethodArgumentTypeMismatchException m ? m.getName() : e.getPropertyName();
        return ResponseEntity.badRequest().body(noValidos(List.of(error(campo, "Debe ser un número entero."))));
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<Map<String, String>> errores = e.getBindingResult().getFieldErrors().stream()
                .map(err -> error(err.getField(), err.getDefaultMessage()))
                .toList();
        return ResponseEntity.badRequest().body(noValidos(errores));
    }

    /**
     * Cuerpo JSON mal formado o con un tipo incorrecto ({@code "abc"} o {@code 1.5} donde va un entero):
     * 400 con el campo afectado, sin los detalles del analizador (constitución V).
     */
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(
            HttpMessageNotReadableException e, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        Map<String, String> error = e.getMostSpecificCause() instanceof JacksonException j
                        && j.getPath() != null && !j.getPath().isEmpty()
                        && j.getPath().getLast().getPropertyName() != null
                ? error(j.getPath().getLast().getPropertyName(), "Debe ser un número entero.")
                : error("cuerpo", "El cuerpo de la petición no es un JSON válido.");
        return ResponseEntity.badRequest().body(noValidos(List.of(error)));
    }

    private static ProblemDetail noValidos(List<Map<String, String>> errores) {
        ProblemDetail problema = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                "Revisa los parámetros indicados en «errores».");
        problema.setTitle(NO_VALIDOS);
        problema.setProperty("errores", errores);
        return problema;
    }

    private static Map<String, String> error(String campo, String mensaje) {
        return Map.of("campo", campo, "mensaje", mensaje);
    }
}
