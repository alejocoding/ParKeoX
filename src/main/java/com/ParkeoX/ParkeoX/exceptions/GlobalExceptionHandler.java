package com.ParkeoX.ParkeoX.exceptions;

import com.ParkeoX.ParkeoX.security.auth.MessageResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Traduce las excepciones de los servicios a respuestas HTTP con el mismo formato {"message": "..."}
 * que usa el login. Sin esto, cualquier excepcion llegaba al cliente como 401 (la ruta /error
 * esta protegida) y el front interpretaba que la sesion habia expirado.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<MessageResponse> handleNotFound(NotFoundException e) {
        return build(HttpStatus.NOT_FOUND, e.getMessage());
    }

    // Se relanzan para que las resuelva Spring Security (401 si no hay sesion, 403 si falta permiso)
    // con los handlers de SecurityConfig; sin esto caerian en handleRuntime, ya que son RuntimeException.
    @ExceptionHandler({AccessDeniedException.class, AuthenticationException.class})
    public void rethrowSecurity(RuntimeException e) {
        throw e;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<MessageResponse> handleIntegrity(DataIntegrityViolationException e) {
        log.warn("Violacion de integridad de datos: {}", e.getMostSpecificCause().getMessage());
        return build(HttpStatus.CONFLICT, "La operacion viola una restriccion de datos (valor duplicado o registro en uso)");
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<MessageResponse> handleBadRequest(Exception e) {
        return build(HttpStatus.BAD_REQUEST, "Los datos enviados no son validos");
    }

    // Los servicios lanzan RuntimeException "plana" para reglas de negocio (email repetido, limite de usuarios...):
    // son errores del cliente (400). Cualquier otra excepcion es un fallo inesperado y no se expone su detalle.
    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<MessageResponse> handleRuntime(RuntimeException e) {
        if (e.getClass() == RuntimeException.class) {
            return build(HttpStatus.BAD_REQUEST, e.getMessage());
        }
        log.error("Error inesperado", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor");
    }

    private ResponseEntity<MessageResponse> build(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new MessageResponse(message));
    }
}
