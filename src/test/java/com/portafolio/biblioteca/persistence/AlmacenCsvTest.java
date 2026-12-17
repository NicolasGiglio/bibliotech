package com.portafolio.biblioteca.persistence;

import com.portafolio.biblioteca.model.Libro;
import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.model.Socio;
import com.portafolio.biblioteca.model.TipoSocio;
import com.portafolio.biblioteca.repository.RepositorioEnMemoria;
import com.portafolio.biblioteca.service.BibliotecaService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AlmacenCsvTest {

    @Test
    void escaparYParsearSonInversos() {
        List<String> campos = List.of("simple", "con;punto y coma", "con \"comillas\"", "");
        String linea = String.join(";", campos.stream().map(AlmacenCsv::escapar).toList());
        assertEquals(campos, AlmacenCsv.parsearLinea(linea));
    }

    @Test
    void guardarYCargarConservaElEstado(@TempDir Path carpeta) {
        var repoLibros = new RepositorioEnMemoria<Libro, String>(Libro::getIsbn);
        var repoSocios = new RepositorioEnMemoria<Socio, Integer>(Socio::id);
        var repoPrestamos = new RepositorioEnMemoria<Prestamo, Integer>(Prestamo::getId);
        var servicio = new BibliotecaService(repoLibros, repoSocios, repoPrestamos);

        servicio.registrarLibro("9780134685991", "Effective Java; 3rd \"ed\"", "Joshua Bloch", 2018, "Programación", 2);
        servicio.registrarSocio("Ana", "ana@mail.test", TipoSocio.PREMIUM);
        servicio.prestar("9780134685991", 1, LocalDate.of(2026, 1, 10));

        AlmacenCsv almacen = new AlmacenCsv(carpeta);
        almacen.guardarTodo(repoLibros, repoSocios, repoPrestamos);
        assertTrue(almacen.hayDatos());

        var otrosLibros = new RepositorioEnMemoria<Libro, String>(Libro::getIsbn);
        var otrosSocios = new RepositorioEnMemoria<Socio, Integer>(Socio::id);
        var otrosPrestamos = new RepositorioEnMemoria<Prestamo, Integer>(Prestamo::getId);
        almacen.cargarTodo(otrosLibros, otrosSocios, otrosPrestamos);

        Libro libro = otrosLibros.buscarPorId("9780134685991").orElseThrow();
        assertEquals("Effective Java; 3rd \"ed\"", libro.getTitulo());
        assertEquals(1, libro.getEjemplaresDisponibles());
        assertEquals(TipoSocio.PREMIUM, otrosSocios.buscarPorId(1).orElseThrow().tipo());
        Prestamo p = otrosPrestamos.buscarPorId(1).orElseThrow();
        assertTrue(p.estaActivo());
        assertEquals(LocalDate.of(2026, 2, 9), p.getFechaVencimiento());
    }
}
