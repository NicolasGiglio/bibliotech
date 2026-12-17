package com.portafolio.biblioteca.web;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Punto de entrada del MODO WEB: API REST + panel web en http://localhost:8080
 */
@SpringBootApplication
public class BibliotecaWebApplication {

    public static void main(String[] args) {
        SpringApplication.run(BibliotecaWebApplication.class, args);
    }
}
