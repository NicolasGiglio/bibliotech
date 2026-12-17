package com.portafolio.biblioteca.service;

/**
 * Error de regla de negocio (p. ej. socio con préstamos vencidos, libro sin stock).
 */
public class BibliotecaException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BibliotecaException(String mensaje) {
        super(mensaje);
    }
}
