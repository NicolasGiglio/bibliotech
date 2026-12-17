package com.portafolio.biblioteca.model;

import java.util.Objects;

/**
 * Libro del catálogo. Lleva la cuenta de ejemplares totales y disponibles.
 */
public class Libro {

    private final String isbn;
    private final String titulo;
    private final String autor;
    private final int anio;
    private final String genero;
    private int ejemplaresTotales;
    private int ejemplaresDisponibles;

    public Libro(String isbn, String titulo, String autor, int anio, String genero, int ejemplares) {
        this(isbn, titulo, autor, anio, genero, ejemplares, ejemplares);
    }

    public Libro(String isbn, String titulo, String autor, int anio, String genero,
                 int ejemplaresTotales, int ejemplaresDisponibles) {
        if (!esIsbnValido(isbn)) {
            throw new IllegalArgumentException("ISBN inválido: " + isbn);
        }
        if (titulo == null || titulo.isBlank() || autor == null || autor.isBlank()) {
            throw new IllegalArgumentException("Título y autor son obligatorios");
        }
        if (ejemplaresTotales < 1 || ejemplaresDisponibles < 0 || ejemplaresDisponibles > ejemplaresTotales) {
            throw new IllegalArgumentException("Cantidad de ejemplares inválida");
        }
        this.isbn = normalizarIsbn(isbn);
        this.titulo = titulo.strip();
        this.autor = autor.strip();
        this.anio = anio;
        this.genero = genero == null ? "" : genero.strip();
        this.ejemplaresTotales = ejemplaresTotales;
        this.ejemplaresDisponibles = ejemplaresDisponibles;
    }

    /**
     * Valida un ISBN-13 con su dígito verificador (pesos alternos 1 y 3).
     */
    public static boolean esIsbnValido(String isbn) {
        if (isbn == null) return false;
        String digitos = normalizarIsbn(isbn);
        if (!digitos.matches("\\d{13}")) return false;
        int suma = 0;
        for (int i = 0; i < 12; i++) {
            suma += (digitos.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        int verificador = (10 - suma % 10) % 10;
        return verificador == digitos.charAt(12) - '0';
    }

    public static String normalizarIsbn(String isbn) {
        return isbn.replaceAll("[\\s-]", "");
    }

    public boolean hayDisponibles() {
        return ejemplaresDisponibles > 0;
    }

    public void retirarEjemplar() {
        if (!hayDisponibles()) {
            throw new IllegalStateException("No hay ejemplares disponibles de " + titulo);
        }
        ejemplaresDisponibles--;
    }

    public void devolverEjemplar() {
        if (ejemplaresDisponibles >= ejemplaresTotales) {
            throw new IllegalStateException("Todos los ejemplares ya están en la biblioteca");
        }
        ejemplaresDisponibles++;
    }

    public void agregarEjemplares(int cantidad) {
        if (cantidad < 1) throw new IllegalArgumentException("La cantidad debe ser positiva");
        ejemplaresTotales += cantidad;
        ejemplaresDisponibles += cantidad;
    }

    public String getIsbn() { return isbn; }
    public String getTitulo() { return titulo; }
    public String getAutor() { return autor; }
    public int getAnio() { return anio; }
    public String getGenero() { return genero; }
    public int getEjemplaresTotales() { return ejemplaresTotales; }
    public int getEjemplaresDisponibles() { return ejemplaresDisponibles; }

    @Override
    public boolean equals(Object o) {
        return this == o || (o instanceof Libro otro && isbn.equals(otro.isbn));
    }

    @Override
    public int hashCode() {
        return Objects.hash(isbn);
    }

    @Override
    public String toString() {
        return String.format("%-40s %-25s %4d  [%d/%d]  ISBN %s",
                recortar(titulo, 40), recortar(autor, 25), anio, ejemplaresDisponibles, ejemplaresTotales, isbn);
    }

    private static String recortar(String texto, int max) {
        return texto.length() <= max ? texto : texto.substring(0, max - 1) + "…";
    }
}
