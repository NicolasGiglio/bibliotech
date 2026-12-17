package com.portafolio.biblioteca.web.controller;

import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.service.BibliotecaService;
import com.portafolio.biblioteca.web.config.Persistencia;
import com.portafolio.biblioteca.web.dto.PrestamoDto;
import com.portafolio.biblioteca.web.dto.PrestamoDto.Estado;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/prestamos")
@Tag(name = "Préstamos", description = "Préstamos, devoluciones y multas")
public class PrestamoController {

    private final BibliotecaService servicio;
    private final Persistencia persistencia;
    private final Clock clock;

    public PrestamoController(BibliotecaService servicio, Persistencia persistencia, Clock clock) {
        this.servicio = servicio;
        this.persistencia = persistencia;
        this.clock = clock;
    }

    @GetMapping
    @Operation(summary = "Lista préstamos; filtro opcional ?estado=ACTIVO|VENCIDO|DEVUELTO")
    public List<PrestamoDto.Respuesta> listar(@RequestParam(name = "estado", required = false) Estado estado) {
        LocalDate hoy = LocalDate.now(clock);
        return servicio.listarPrestamos().stream()
                .map(p -> PrestamoDto.Respuesta.de(p, servicio, hoy))
                .filter(r -> estado == null || r.estado() == estado)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Presta un libro a un socio aplicando las reglas de negocio")
    public PrestamoDto.Respuesta prestar(@Valid @RequestBody PrestamoDto.Alta alta) {
        LocalDate hoy = LocalDate.now(clock);
        Prestamo prestamo = servicio.prestar(alta.isbn(), alta.socioId(), hoy);
        persistencia.guardar();
        return PrestamoDto.Respuesta.de(prestamo, servicio, hoy);
    }

    @PostMapping("/{id}/devolucion")
    @Operation(summary = "Registra la devolución y calcula la multa por atraso")
    public PrestamoDto.Devolucion devolver(@PathVariable("id") int id) {
        LocalDate hoy = LocalDate.now(clock);
        BigDecimal multa = servicio.devolver(id, hoy);
        persistencia.guardar();
        Prestamo prestamo = servicio.listarPrestamos().stream()
                .filter(p -> p.getId() == id).findFirst().orElseThrow();
        String mensaje = multa.signum() > 0
                ? "Devolución con atraso: corresponde cobrar una multa"
                : "Devolución registrada a tiempo";
        return new PrestamoDto.Devolucion(PrestamoDto.Respuesta.de(prestamo, servicio, hoy), multa, mensaje);
    }
}
