package bootcamp.micro.account_service.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.support.WebExchangeBindException;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Manejo de la excepción específica de Cuentas (Account Service).
     */
    @ExceptionHandler(AccountException.class)
    public ResponseEntity<ErrorResponse> handleAccountException(AccountException ex) {
        log.error("Error de negocio en Account: {}", ex.getMessage());
        return buildErrorResponse(ex.getStatus().value(), ex.getMessage(), Collections.emptyList());
    }

    /**
     * Manejo de la excepción de Clientes (Si compartes el handler o para mantener consistencia).
     */
    @ExceptionHandler(CustomerException.class)
    public ResponseEntity<ErrorResponse> handleCustomerException(CustomerException ex) {
        log.error("Error de negocio en Customer: {}", ex.getMessage());
        return buildErrorResponse(ex.getStatus().value(), ex.getMessage(), Collections.emptyList());
    }

    /**
     * Manejo de errores de validación de Spring WebFlux (@Valid).
     */
    @ExceptionHandler(WebExchangeBindException.class)
    public ResponseEntity<ErrorResponse> handleValidationExceptions(WebExchangeBindException ex) {
        List<String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.toList());

        log.error("Errores de validación detectados: {}", errors);

        return buildErrorResponse(
                ex.getStatusCode().value(),
                "Error de validación de datos",
                errors
        );
    }

    /**
     * Método privado para reutilizar la creación del ErrorResponse.
     * Sigue el principio DRY (Don't Repeat Yourself).
     */
    private ResponseEntity<ErrorResponse> buildErrorResponse(int status, String message, List<String> details) {
        ErrorResponse error = new ErrorResponse(
                status,
                message,
                LocalDateTime.now(),
                details
        );
        return ResponseEntity.status(status).body(error);
    }
}