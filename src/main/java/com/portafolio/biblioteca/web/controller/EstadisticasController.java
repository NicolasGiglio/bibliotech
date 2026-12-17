package com.portafolio.biblioteca.web.controller;

import com.portafolio.biblioteca.model.Libro;
import com.portafolio.biblioteca.service.BibliotecaService;
import com.portafolio.biblioteca.web.dto.EstadisticasDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/estadisticas")
@Tag(name = "Estadísticas", description = "Indicadores para el panel")
public class EstadisticasController {

    private final BibliotecaService servicio;
    private final Clock clock;

    public EstadisticasController(BibliotecaService servicio, Clock clock) {
        this.servicio = servicio;
        this.clock = clock;
    }

    @GetMapping
    @Operation(summary = "Totales, préstamos vencidos, multas pendientes y top 5 de libros más prestados")
    public EstadisticasDto obtener() {
        LocalDate hoy = LocalDate.now(clock);
        List<Libro> libros = servicio.listarLibros();
        List<EstadisticasDto.Ranking> ranking = servicio.masPrestados(5).entrySet().stream()
                .map(e -> new EstadisticasDto.Ranking(e.getKey().getIsbn(), e.getKey().getTitulo(),
                        e.getKey().getAutor(), e.getValue()))
                .toList();
        return new EstadisticasDto(
                libros.size(),
                libros.stream().mapToInt(Libro::getEjemplaresTotales).sum(),
                libros.stream().mapToInt(Libro::getEjemplaresDisponibles).sum(),
                servicio.listarSocios().size(),
                servicio.prestamosActivos().size(),
                servicio.prestamosVencidos(hoy).size(),
                servicio.multasPendientes(hoy),
                ranking);
    }
}
