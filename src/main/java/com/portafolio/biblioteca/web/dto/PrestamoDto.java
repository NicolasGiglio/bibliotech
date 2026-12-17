package com.portafolio.biblioteca.web.dto;

import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.service.BibliotecaService;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public final class PrestamoDto {

    private PrestamoDto() {
    }

    public enum Estado { ACTIVO, VENCIDO, DEVUELTO }

    public record Alta(
            @Schema(example = "9789500730082") @NotBlank(message = "Elegí un libro") String isbn,
            @Schema(example = "1") @NotNull(message = "Elegí un socio") Integer socioId) {
    }

    public record Respuesta(int id, String isbn, String libro, int socioId, String socio,
                            LocalDate fechaPrestamo, LocalDate fechaVencimiento, LocalDate fechaDevolucion,
                            Estado estado, long diasAtraso, BigDecimal multa) {

        public static Respuesta de(Prestamo p, BibliotecaService servicio, LocalDate hoy) {
            Estado estado = !p.estaActivo() ? Estado.DEVUELTO : p.estaVencido(hoy) ? Estado.VENCIDO : Estado.ACTIVO;
            return new Respuesta(p.getId(), p.getIsbn(), servicio.nombreLibro(p.getIsbn()),
                    p.getSocioId(), servicio.nombreSocio(p.getSocioId()),
                    p.getFechaPrestamo(), p.getFechaVencimiento(), p.getFechaDevolucion().orElse(null),
                    estado, p.diasAtraso(hoy), p.multa(hoy));
        }
    }

    public record Devolucion(Respuesta prestamo, BigDecimal multa, String mensaje) {
    }
}
