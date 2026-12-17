package com.portafolio.biblioteca.web.config;

/**
 * Guarda el estado actual en disco. Los controladores la invocan después de cada cambio.
 */
public class Persistencia {

    private final Runnable accionGuardar;

    public Persistencia(Runnable accionGuardar) {
        this.accionGuardar = accionGuardar;
    }

    public synchronized void guardar() {
        accionGuardar.run();
    }
}
