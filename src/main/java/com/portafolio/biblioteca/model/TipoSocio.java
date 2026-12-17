package com.portafolio.biblioteca.model;

/**
 * Cada tipo de socio define cuántos libros puede tener a la vez y por cuántos días.
 */
public enum TipoSocio {
    ESTANDAR(3, 14),
    PREMIUM(6, 30);

    private final int maxPrestamos;
    private final int diasPrestamo;

    TipoSocio(int maxPrestamos, int diasPrestamo) {
        this.maxPrestamos = maxPrestamos;
        this.diasPrestamo = diasPrestamo;
    }

    public int getMaxPrestamos() {
        return maxPrestamos;
    }

    public int getDiasPrestamo() {
        return diasPrestamo;
    }
}
