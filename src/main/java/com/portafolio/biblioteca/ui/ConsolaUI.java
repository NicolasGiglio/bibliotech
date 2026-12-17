package com.portafolio.biblioteca.ui;

import com.portafolio.biblioteca.model.Libro;
import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.model.Socio;
import com.portafolio.biblioteca.model.TipoSocio;
import com.portafolio.biblioteca.service.BibliotecaException;
import com.portafolio.biblioteca.service.BibliotecaService;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

/**
 * Interfaz de usuario por consola (menú interactivo).
 */
public class ConsolaUI {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat MONEDA = NumberFormat.getCurrencyInstance(Locale.forLanguageTag("es-AR"));

    private final BibliotecaService servicio;
    private final Scanner in;
    private final Runnable alGuardar;

    public ConsolaUI(BibliotecaService servicio, Scanner in, Runnable alGuardar) {
        this.servicio = servicio;
        this.in = in;
        this.alGuardar = alGuardar;
    }

    public void iniciar() {
        titulo("📚 BiblioTech — Gestión de biblioteca");
        boolean salir = false;
        while (!salir) {
            System.out.println("""

                     1) Listar libros          6) Registrar préstamo
                     2) Buscar libros          7) Registrar devolución
                     3) Registrar libro        8) Préstamos activos
                     4) Listar socios          9) Préstamos vencidos y multas
                     5) Registrar socio       10) Ranking de libros más prestados
                     0) Guardar y salir""");
            try {
                switch (leerEntero("Opción")) {
                    case 1 -> mostrarLibros(servicio.listarLibros());
                    case 2 -> mostrarLibros(servicio.buscarLibros(leerTexto("Texto a buscar")));
                    case 3 -> registrarLibro();
                    case 4 -> servicio.listarSocios().forEach(s -> System.out.println("  " + s));
                    case 5 -> registrarSocio();
                    case 6 -> registrarPrestamo();
                    case 7 -> registrarDevolucion();
                    case 8 -> mostrarPrestamos(servicio.prestamosActivos());
                    case 9 -> mostrarVencidos();
                    case 10 -> mostrarRanking();
                    case 0 -> salir = true;
                    default -> error("Opción inexistente");
                }
                if (!salir) alGuardar.run();
            } catch (BibliotecaException | IllegalArgumentException | IllegalStateException ex) {
                error(ex.getMessage());
            }
        }
        alGuardar.run();
        System.out.println("Datos guardados. ¡Hasta luego!");
    }

    // ------------------------------------------------------------- acciones

    private void registrarLibro() {
        String isbn = leerTexto("ISBN-13");
        if (!Libro.esIsbnValido(isbn)) {
            throw new IllegalArgumentException("ISBN-13 inválido (revisá el dígito verificador)");
        }
        Libro libro = servicio.registrarLibro(isbn, leerTexto("Título"), leerTexto("Autor"),
                leerEntero("Año"), leerTexto("Género"), leerEntero("Ejemplares"));
        ok("Libro registrado: " + libro.getTitulo() + " (" + libro.getEjemplaresTotales() + " ejemplares)");
    }

    private void registrarSocio() {
        String nombre = leerTexto("Nombre");
        String email = leerTexto("Email");
        TipoSocio tipo = leerTexto("¿Premium? (s/n)").equalsIgnoreCase("s") ? TipoSocio.PREMIUM : TipoSocio.ESTANDAR;
        Socio socio = servicio.registrarSocio(nombre, email, tipo);
        ok("Socio registrado: " + socio);
    }

    private void registrarPrestamo() {
        String isbn = leerTexto("ISBN del libro");
        int socioId = leerEntero("Número de socio");
        Prestamo p = servicio.prestar(isbn, socioId, LocalDate.now());
        ok("Préstamo #" + p.getId() + " registrado. Vence el " + p.getFechaVencimiento().format(FECHA));
    }

    private void registrarDevolucion() {
        BigDecimal multa = servicio.devolver(leerEntero("Número de préstamo"), LocalDate.now());
        if (multa.signum() > 0) {
            ok("Devolución registrada con atraso. Multa a cobrar: " + MONEDA.format(multa));
        } else {
            ok("Devolución registrada a tiempo. ¡Gracias!");
        }
    }

    // ------------------------------------------------------------- listados

    private void mostrarLibros(List<Libro> libros) {
        if (libros.isEmpty()) {
            System.out.println("  (sin resultados)");
            return;
        }
        System.out.printf("  %-40s %-25s %4s  %s%n", "TÍTULO", "AUTOR", "AÑO", "DISP.");
        libros.forEach(l -> System.out.println("  " + l));
    }

    private void mostrarPrestamos(List<Prestamo> prestamos) {
        if (prestamos.isEmpty()) {
            System.out.println("  (no hay préstamos)");
            return;
        }
        LocalDate hoy = LocalDate.now();
        for (Prestamo p : prestamos) {
            System.out.printf("  #%-3d %-35s → %-20s vence %s%s%n",
                    p.getId(), servicio.nombreLibro(p.getIsbn()), servicio.nombreSocio(p.getSocioId()),
                    p.getFechaVencimiento().format(FECHA),
                    p.estaVencido(hoy) ? "  ⚠ VENCIDO (" + p.diasAtraso(hoy) + " días)" : "");
        }
    }

    private void mostrarVencidos() {
        LocalDate hoy = LocalDate.now();
        List<Prestamo> vencidos = servicio.prestamosVencidos(hoy);
        mostrarPrestamos(vencidos);
        if (!vencidos.isEmpty()) {
            System.out.println("  Multas acumuladas a hoy: " + MONEDA.format(servicio.multasPendientes(hoy)));
        }
    }

    private void mostrarRanking() {
        Map<Libro, Long> ranking = servicio.masPrestados(5);
        int pos = 1;
        for (Map.Entry<Libro, Long> e : ranking.entrySet()) {
            System.out.printf("  %d. %-40s %d préstamo(s)%n", pos++, e.getKey().getTitulo(), e.getValue());
        }
    }

    // ------------------------------------------------------------- entrada / salida

    private String leerTexto(String etiqueta) {
        System.out.print("  " + etiqueta + ": ");
        return in.hasNextLine() ? in.nextLine().strip() : "0";
    }

    private int leerEntero(String etiqueta) {
        while (true) {
            String valor = leerTexto(etiqueta);
            try {
                return Integer.parseInt(valor);
            } catch (NumberFormatException ex) {
                error("Ingresá un número entero");
            }
        }
    }

    private static void titulo(String texto) {
        System.out.println("═".repeat(60));
        System.out.println("  " + texto);
        System.out.println("═".repeat(60));
    }

    private static void ok(String mensaje) {
        System.out.println("  ✔ " + mensaje);
    }

    private static void error(String mensaje) {
        System.out.println("  ✖ " + mensaje);
    }
}
