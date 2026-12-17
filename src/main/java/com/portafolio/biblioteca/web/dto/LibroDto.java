package com.portafolio.biblioteca.web.dto;

import com.portafolio.biblioteca.model.Libro;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * DTOs de libros: lo que entra (Alta) y lo que sale (Respuesta) por la API.
 */
public final class LibroDto {

    private LibroDto() {
    }

    public record Alta(
            @Schema(example = "978-0-13-468599-1") @NotBlank(message = "El ISBN es obligatorio") String isbn,
            @Schema(example = "Effective Java") @NotBlank(message = "El título es obligatorio") @Size(max = 150) String titulo,
            @Schema(example = "Joshua Bloch") @NotBlank(message = "El autor es obligatorio") @Size(max = 100) String autor,
            @Schema(example = "2018") @NotNull(message = "El año es obligatorio")
            @Min(value = 1450, message = "Año inválido") @Max(value = 2100, message = "Año inválido") Integer anio,
            @Schema(example = "Programación") @Size(max = 60) String genero,
            @Schema(example = "2") @NotNull(message = "Indicá la cantidad de ejemplares")
            @Min(value = 1, message = "Debe haber al menos 1 ejemplar") @Max(value = 500) Integer ejemplares) {
    }

    public record Respuesta(String isbn, String titulo, String autor, int anio, String genero,
                            int ejemplaresTotales, int ejemplaresDisponibles) {

        public static Respuesta de(Libro l) {
            return new Respuesta(l.getIsbn(), l.getTitulo(), l.getAutor(), l.getAnio(), l.getGenero(),
                    l.getEjemplaresTotales(), l.getEjemplaresDisponibles());
        }
    }
}
