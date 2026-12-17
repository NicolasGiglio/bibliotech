package com.portafolio.biblioteca.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

/**
 * Préstamo de un libro a un socio. Calcula atraso y multa.
 */
public class Prestamo {

    /** Multa por cada día de atraso. */
    public static final BigDecimal MULTA_POR_DIA = new BigDecimal("500.00");

    private final int id;
    private final String isbn;
    private final int socioId;
    private final LocalDate fechaPrestamo;
    private final LocalDate fechaVencimiento;
    private LocalDate fechaDevolucion;

    public Prestamo(int id, String isbn, int socioId, LocalDate fechaPrestamo, LocalDate fechaVencimiento,
                    LocalDate fechaDevolucion) {
        if (fechaVencimiento.isBefore(fechaPrestamo)) {
            throw new IllegalArgumentException("El vencimiento no puede ser anterior al préstamo");
        }
        this.id = id;
        this.isbn = isbn;
        this.socioId = socioId;
        this.fechaPrestamo = fechaPrestamo;
        this.fechaVencimiento = fechaVencimiento;
        this.fechaDevolucion = fechaDevolucion;
    }

    public boolean estaActivo() {
        return fechaDevolucion == null;
    }

    /** Un préstamo está vencido si sigue activo y la fecha dada es posterior al vencimiento. */
    public boolean estaVencido(LocalDate hoy) {
        return estaActivo() && hoy.isAfter(fechaVencimiento);
    }

    /** Días de atraso a la fecha indicada (o a la fecha de devolución, si ya se devolvió). */
    public long diasAtraso(LocalDate hoy) {
        LocalDate referencia = estaActivo() ? hoy : fechaDevolucion;
        return Math.max(0, ChronoUnit.DAYS.between(fechaVencimiento, referencia));
    }

    public BigDecimal multa(LocalDate hoy) {
        return MULTA_POR_DIA.multiply(BigDecimal.valueOf(diasAtraso(hoy)));
    }

    public void registrarDevolucion(LocalDate fecha) {
        if (!estaActivo()) {
            throw new IllegalStateException("El préstamo #" + id + " ya fue devuelto");
        }
        if (fecha.isBefore(fechaPrestamo)) {
            throw new IllegalArgumentException("La devolución no puede ser anterior al préstamo");
        }
        this.fechaDevolucion = fecha;
    }

    public int getId() { return id; }
    public String getIsbn() { return isbn; }
    public int getSocioId() { return socioId; }
    public LocalDate getFechaPrestamo() { return fechaPrestamo; }
    public LocalDate getFechaVencimiento() { return fechaVencimiento; }
    public Optional<LocalDate> getFechaDevolucion() { return Optional.ofNullable(fechaDevolucion); }
}
