package com.portafolio.biblioteca.web.controller;

import com.portafolio.biblioteca.service.BibliotecaException;
import com.portafolio.biblioteca.service.RecursoNoEncontradoException;
import com.portafolio.biblioteca.web.dto.ErrorDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Traduce las excepciones a respuestas HTTP con un formato JSON uniforme.
 *
 * <ul>
 *   <li>400: datos mal formados o que no pasan la validación</li>
 *   <li>404: el recurso no existe</li>
 *   <li>409: se viola una regla de negocio (sin stock, préstamos vencidos, etc.)</li>
 * </ul>
 */
@RestControllerAdvice
public class ManejadorErrores {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> validacion(MethodArgumentNotValidException ex) {
        Map<String, String> campos = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> campos.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ErrorDto error = new ErrorDto(400, "Datos inválidos", "Revisá los campos marcados", campos, Instant.now());
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorDto> malFormado(Exception ex) {
        return responder(HttpStatus.BAD_REQUEST, "La solicitud tiene un formato inválido");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorDto> argumentoInvalido(IllegalArgumentException ex) {
        return responder(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<ErrorDto> noEncontrado(RecursoNoEncontradoException ex) {
        return responder(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler({BibliotecaException.class, IllegalStateException.class})
    public ResponseEntity<ErrorDto> reglaDeNegocio(RuntimeException ex) {
        return responder(HttpStatus.CONFLICT, ex.getMessage());
    }

    private static ResponseEntity<ErrorDto> responder(HttpStatus status, String mensaje) {
        return ResponseEntity.status(status).body(ErrorDto.de(status.value(), status.getReasonPhrase(), mensaje));
    }
}
