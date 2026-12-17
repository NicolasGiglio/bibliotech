package com.portafolio.biblioteca.web.config;

import com.portafolio.biblioteca.DatosDemo;
import com.portafolio.biblioteca.model.Libro;
import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.model.Socio;
import com.portafolio.biblioteca.persistence.AlmacenCsv;
import com.portafolio.biblioteca.repository.Repositorio;
import com.portafolio.biblioteca.repository.RepositorioEnMemoria;
import com.portafolio.biblioteca.service.BibliotecaService;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;

/**
 * Conecta las clases del dominio (que no conocen Spring) con el contenedor de Spring.
 * Así el mismo código de negocio sirve para la consola y para la web.
 */
@Configuration
public class BibliotecaConfig {

    private static final Logger log = LoggerFactory.getLogger(BibliotecaConfig.class);

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }

    @Bean
    public Repositorio<Libro, String> repositorioLibros() {
        return new RepositorioEnMemoria<>(Libro::getIsbn);
    }

    @Bean
    public Repositorio<Socio, Integer> repositorioSocios() {
        return new RepositorioEnMemoria<>(Socio::id);
    }

    @Bean
    public Repositorio<Prestamo, Integer> repositorioPrestamos() {
        return new RepositorioEnMemoria<>(Prestamo::getId);
    }

    @Bean
    public AlmacenCsv almacenCsv(@Value("${biblioteca.datos:datos}") String carpeta) {
        return new AlmacenCsv(Path.of(carpeta));
    }

    @Bean
    public Persistencia persistencia(AlmacenCsv almacen,
                                     Repositorio<Libro, String> libros,
                                     Repositorio<Socio, Integer> socios,
                                     Repositorio<Prestamo, Integer> prestamos) {
        return new Persistencia(() -> almacen.guardarTodo(libros, socios, prestamos));
    }

    @Bean
    public BibliotecaService bibliotecaService(Repositorio<Libro, String> libros,
                                               Repositorio<Socio, Integer> socios,
                                               Repositorio<Prestamo, Integer> prestamos,
                                               AlmacenCsv almacen, Persistencia persistencia, Clock clock) {
        BibliotecaService servicio = new BibliotecaService(libros, socios, prestamos);
        if (almacen.hayDatos()) {
            almacen.cargarTodo(libros, socios, prestamos);
            log.info("Datos cargados: {} libros, {} socios", libros.listar().size(), socios.listar().size());
        } else {
            DatosDemo.cargar(servicio, LocalDate.now(clock));
            persistencia.guardar();
            log.info("Primera ejecución: se cargaron datos de demostración");
        }
        return servicio;
    }

    @Bean
    public OpenAPI documentacionApi() {
        return new OpenAPI().info(new Info()
                .title("BiblioTech API")
                .version("2.0.0")
                .description("API REST para gestionar el catálogo, los socios y los préstamos de una biblioteca."));
    }
}
