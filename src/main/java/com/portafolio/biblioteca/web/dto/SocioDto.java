package com.portafolio.biblioteca.web.dto;

import com.portafolio.biblioteca.model.Socio;
import com.portafolio.biblioteca.model.TipoSocio;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class SocioDto {

    private SocioDto() {
    }

    public record Alta(
            @Schema(example = "Lucía Fernández") @NotBlank(message = "El nombre es obligatorio") @Size(max = 100) String nombre,
            @Schema(example = "lucia@mail.test") @NotBlank(message = "El email es obligatorio")
            @Email(message = "Email inválido") String email,
            @NotNull(message = "Elegí el tipo de socio") TipoSocio tipo) {
    }

    public record Respuesta(int id, String nombre, String email, TipoSocio tipo,
                            int maxPrestamos, int diasPrestamo, int prestamosActivos, boolean tieneVencidos) {

        public static Respuesta de(Socio s, int prestamosActivos, boolean tieneVencidos) {
            return new Respuesta(s.id(), s.nombre(), s.email(), s.tipo(),
                    s.tipo().getMaxPrestamos(), s.tipo().getDiasPrestamo(), prestamosActivos, tieneVencidos);
        }
    }
}
