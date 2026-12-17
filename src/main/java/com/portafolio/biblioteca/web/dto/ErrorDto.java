package com.portafolio.biblioteca.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * Formato uniforme de error de la API.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ErrorDto(int status, String error, String mensaje, Map<String, String> campos, Instant timestamp) {

    public static ErrorDto de(int status, String error, String mensaje) {
        return new ErrorDto(status, error, mensaje, Map.of(), Instant.now());
    }
}
