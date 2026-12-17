package com.portafolio.biblioteca.web.controller;

import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.model.Socio;
import com.portafolio.biblioteca.service.BibliotecaService;
import com.portafolio.biblioteca.web.config.Persistencia;
import com.portafolio.biblioteca.web.dto.SocioDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/socios")
@Tag(name = "Socios", description = "Alta y consulta de socios")
public class SocioController {

    private final BibliotecaService servicio;
    private final Persistencia persistencia;
    private final Clock clock;

    public SocioController(BibliotecaService servicio, Persistencia persistencia, Clock clock) {
        this.servicio = servicio;
        this.persistencia = persistencia;
        this.clock = clock;
    }

    @GetMapping
    @Operation(summary = "Lista los socios con su cantidad de préstamos activos")
    public List<SocioDto.Respuesta> listar() {
        return servicio.listarSocios().stream().map(this::aRespuesta).toList();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Detalle de un socio")
    public SocioDto.Respuesta obtener(@PathVariable("id") int id) {
        return aRespuesta(servicio.obtenerSocio(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra un socio (el email no puede repetirse)")
    public SocioDto.Respuesta registrar(@Valid @RequestBody SocioDto.Alta alta) {
        Socio socio = servicio.registrarSocio(alta.nombre(), alta.email(), alta.tipo());
        persistencia.guardar();
        return aRespuesta(socio);
    }

    private SocioDto.Respuesta aRespuesta(Socio socio) {
        LocalDate hoy = LocalDate.now(clock);
        List<Prestamo> activos = servicio.prestamosActivosDe(socio.id());
        return SocioDto.Respuesta.de(socio, activos.size(), activos.stream().anyMatch(p -> p.estaVencido(hoy)));
    }
}
