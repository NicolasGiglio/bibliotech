package com.portafolio.biblioteca.web.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * Indicadores para el panel principal.
 */
public record EstadisticasDto(int titulos, int ejemplares, int ejemplaresDisponibles, int socios,
                              int prestamosActivos, int prestamosVencidos, BigDecimal multasPendientes,
                              List<Ranking> masPrestados) {

    public record Ranking(String isbn, String titulo, String autor, long prestamos) {
    }
}
