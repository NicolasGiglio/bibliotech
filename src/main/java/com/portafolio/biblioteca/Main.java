package com.portafolio.biblioteca;

import com.portafolio.biblioteca.model.Libro;
import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.model.Socio;
import com.portafolio.biblioteca.persistence.AlmacenCsv;
import com.portafolio.biblioteca.repository.Repositorio;
import com.portafolio.biblioteca.repository.RepositorioEnMemoria;
import com.portafolio.biblioteca.service.BibliotecaService;
import com.portafolio.biblioteca.ui.ConsolaUI;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Scanner;

/**
 * Punto de entrada del MODO CONSOLA: arma las dependencias (inyección manual) y lanza el menú.
 * La versión web se inicia con {@link com.portafolio.biblioteca.web.BibliotecaWebApplication}.
 */
public class Main {

    public static void main(String[] args) {
        System.setOut(new PrintStream(System.out, true, StandardCharsets.UTF_8));

        Repositorio<Libro, String> libros = new RepositorioEnMemoria<>(Libro::getIsbn);
        Repositorio<Socio, Integer> socios = new RepositorioEnMemoria<>(Socio::id);
        Repositorio<Prestamo, Integer> prestamos = new RepositorioEnMemoria<>(Prestamo::getId);

        BibliotecaService servicio = new BibliotecaService(libros, socios, prestamos);
        AlmacenCsv almacen = new AlmacenCsv(Path.of(args.length > 0 ? args[0] : "datos"));

        if (almacen.hayDatos()) {
            almacen.cargarTodo(libros, socios, prestamos);
        } else {
            DatosDemo.cargar(servicio, LocalDate.now());
        }

        Runnable guardar = () -> almacen.guardarTodo(libros, socios, prestamos);
        new ConsolaUI(servicio, new Scanner(System.in, StandardCharsets.UTF_8), guardar).iniciar();
    }
}
