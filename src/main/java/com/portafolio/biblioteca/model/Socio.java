package com.portafolio.biblioteca.model;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Socio de la biblioteca (inmutable, implementado como record).
 */
public record Socio(int id, String nombre, String email, TipoSocio tipo) {

    private static final Pattern EMAIL = Pattern.compile("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$");

    public Socio {
        Objects.requireNonNull(tipo, "El tipo de socio es obligatorio");
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (email == null || !EMAIL.matcher(email).matches()) {
            throw new IllegalArgumentException("Email inválido: " + email);
        }
        nombre = nombre.strip();
        email = email.strip().toLowerCase();
    }

    @Override
    public String toString() {
        return String.format("#%d %s <%s> [%s]", id, nombre, email, tipo);
    }
}
