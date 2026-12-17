package com.portafolio.biblioteca.web.controller;

import com.portafolio.biblioteca.model.Libro;
import com.portafolio.biblioteca.service.BibliotecaService;
import com.portafolio.biblioteca.web.config.Persistencia;
import com.portafolio.biblioteca.web.dto.LibroDto;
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

import java.util.List;

@RestController
@RequestMapping("/api/libros")
@Tag(name = "Libros", description = "Catálogo de la biblioteca")
public class LibroController {

    private final BibliotecaService servicio;
    private final Persistencia persistencia;

    public LibroController(BibliotecaService servicio, Persistencia persistencia) {
        this.servicio = servicio;
        this.persistencia = persistencia;
    }

    @GetMapping
    @Operation(summary = "Lista el catálogo; con ?q= busca por título, autor o género")
    public List<LibroDto.Respuesta> listar(@RequestParam(name = "q", required = false) String q) {
        List<Libro> libros = (q == null || q.isBlank()) ? servicio.listarLibros() : servicio.buscarLibros(q);
        return libros.stream().map(LibroDto.Respuesta::de).toList();
    }

    @GetMapping("/{isbn}")
    @Operation(summary = "Detalle de un libro")
    public LibroDto.Respuesta obtener(@PathVariable("isbn") String isbn) {
        return LibroDto.Respuesta.de(servicio.obtenerLibro(isbn));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Registra un libro (si el ISBN ya existe, suma ejemplares)")
    public LibroDto.Respuesta registrar(@Valid @RequestBody LibroDto.Alta alta) {
        Libro libro = servicio.registrarLibro(alta.isbn(), alta.titulo(), alta.autor(), alta.anio(),
                alta.genero(), alta.ejemplares());
        persistencia.guardar();
        return LibroDto.Respuesta.de(libro);
    }
}
