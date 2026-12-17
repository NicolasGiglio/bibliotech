package com.portafolio.biblioteca.service;

/**
 * Se lanza cuando se pide un libro, socio o préstamo que no existe.
 */
public class RecursoNoEncontradoException extends BibliotecaException {

    private static final long serialVersionUID = 1L;

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
