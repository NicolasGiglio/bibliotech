package com.portafolio.biblioteca.service;

import com.portafolio.biblioteca.model.Libro;
import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.model.Socio;
import com.portafolio.biblioteca.model.TipoSocio;
import com.portafolio.biblioteca.repository.Repositorio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Lógica de negocio de la biblioteca. Las fechas se reciben como parámetro
 * para que las reglas (vencimientos, multas) sean fáciles de testear.
 *
 * <p>No depende de ningún framework: la usan tanto la consola como la capa web.
 * Los métodos son {@code synchronized} porque en la versión web varios usuarios
 * pueden operar a la vez y las reglas (verificar stock y luego descontarlo) deben ser atómicas.</p>
 */
public class BibliotecaService {

    private final Repositorio<Libro, String> libros;
    private final Repositorio<Socio, Integer> socios;
    private final Repositorio<Prestamo, Integer> prestamos;

    public BibliotecaService(Repositorio<Libro, String> libros,
                             Repositorio<Socio, Integer> socios,
                             Repositorio<Prestamo, Integer> prestamos) {
        this.libros = libros;
        this.socios = socios;
        this.prestamos = prestamos;
    }

    // ------------------------------------------------------------- libros

    public synchronized Libro registrarLibro(String isbn, String titulo, String autor, int anio, String genero, int ejemplares) {
        String normalizado = Libro.normalizarIsbn(isbn);
        if (libros.existe(normalizado)) {
            Libro existente = libros.buscarPorId(normalizado).orElseThrow();
            existente.agregarEjemplares(ejemplares);
            return libros.guardar(existente);
        }
        return libros.guardar(new Libro(isbn, titulo, autor, anio, genero, ejemplares));
    }

    /** Búsqueda por título, autor o género, sin distinguir mayúsculas. */
    public synchronized List<Libro> buscarLibros(String texto) {
        String q = texto.toLowerCase(Locale.ROOT).strip();
        return libros.listar().stream()
                .filter(l -> (l.getTitulo() + " " + l.getAutor() + " " + l.getGenero())
                        .toLowerCase(Locale.ROOT).contains(q))
                .sorted(Comparator.comparing(Libro::getTitulo))
                .toList();
    }

    public synchronized List<Libro> listarLibros() {
        return libros.listar().stream().sorted(Comparator.comparing(Libro::getTitulo)).toList();
    }

    public synchronized Libro obtenerLibro(String isbn) {
        return libros.buscarPorId(Libro.normalizarIsbn(isbn))
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe un libro con ISBN " + isbn));
    }

    // ------------------------------------------------------------- socios

    public synchronized Socio registrarSocio(String nombre, String email, TipoSocio tipo) {
        boolean emailRepetido = socios.listar().stream().anyMatch(s -> s.email().equalsIgnoreCase(email.strip()));
        if (emailRepetido) {
            throw new BibliotecaException("Ya existe un socio con el email " + email);
        }
        int id = siguienteId(socios.listar(), Socio::id);
        return socios.guardar(new Socio(id, nombre, email, tipo));
    }

    public synchronized List<Socio> listarSocios() {
        return socios.listar();
    }

    public synchronized Socio obtenerSocio(int id) {
        return socios.buscarPorId(id)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el socio #" + id));
    }

    // ------------------------------------------------------------- préstamos

    public synchronized Prestamo prestar(String isbn, int socioId, LocalDate fecha) {
        Libro libro = obtenerLibro(isbn);
        Socio socio = obtenerSocio(socioId);

        List<Prestamo> activos = prestamosActivosDe(socioId);
        if (activos.stream().anyMatch(p -> p.estaVencido(fecha))) {
            throw new BibliotecaException(socio.nombre() + " tiene préstamos vencidos sin devolver");
        }
        if (activos.size() >= socio.tipo().getMaxPrestamos()) {
            throw new BibliotecaException(socio.nombre() + " alcanzó el máximo de "
                    + socio.tipo().getMaxPrestamos() + " préstamos simultáneos");
        }
        if (activos.stream().anyMatch(p -> p.getIsbn().equals(libro.getIsbn()))) {
            throw new BibliotecaException(socio.nombre() + " ya tiene un ejemplar de «" + libro.getTitulo() + "»");
        }
        if (!libro.hayDisponibles()) {
            throw new BibliotecaException("No hay ejemplares disponibles de «" + libro.getTitulo() + "»");
        }

        libro.retirarEjemplar();
        libros.guardar(libro);
        int id = siguienteId(prestamos.listar(), Prestamo::getId);
        return prestamos.guardar(new Prestamo(id, libro.getIsbn(), socioId, fecha,
                fecha.plusDays(socio.tipo().getDiasPrestamo()), null));
    }

    /**
     * Registra la devolución y devuelve la multa correspondiente (0 si se devolvió a tiempo).
     */
    public synchronized BigDecimal devolver(int prestamoId, LocalDate fecha) {
        Prestamo prestamo = prestamos.buscarPorId(prestamoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe el préstamo #" + prestamoId));
        if (!prestamo.estaActivo()) {
            throw new BibliotecaException("El préstamo #" + prestamoId + " ya fue devuelto");
        }
        prestamo.registrarDevolucion(fecha);
        prestamos.guardar(prestamo);

        libros.buscarPorId(prestamo.getIsbn()).ifPresent(libro -> {
            libro.devolverEjemplar();
            libros.guardar(libro);
        });
        return prestamo.multa(fecha);
    }

    /** Todos los préstamos, del más reciente al más antiguo. */
    public synchronized List<Prestamo> listarPrestamos() {
        return prestamos.listar().stream()
                .sorted(Comparator.comparing(Prestamo::getFechaPrestamo).thenComparing(Prestamo::getId).reversed())
                .toList();
    }

    public synchronized List<Prestamo> prestamosActivos() {
        return prestamos.listar().stream().filter(Prestamo::estaActivo).toList();
    }

    public synchronized List<Prestamo> prestamosActivosDe(int socioId) {
        return prestamos.listar().stream()
                .filter(p -> p.estaActivo() && p.getSocioId() == socioId)
                .toList();
    }

    public synchronized List<Prestamo> prestamosVencidos(LocalDate hoy) {
        return prestamos.listar().stream()
                .filter(p -> p.estaVencido(hoy))
                .sorted(Comparator.comparing(Prestamo::getFechaVencimiento))
                .toList();
    }

    // ------------------------------------------------------------- reportes

    /** Los N libros más prestados (histórico), de mayor a menor. */
    public synchronized Map<Libro, Long> masPrestados(int limite) {
        Map<String, Long> conteo = prestamos.listar().stream()
                .collect(Collectors.groupingBy(Prestamo::getIsbn, Collectors.counting()));
        return conteo.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(limite)
                .filter(e -> libros.existe(e.getKey()))
                .collect(Collectors.toMap(
                        e -> libros.buscarPorId(e.getKey()).orElseThrow(),
                        Map.Entry::getValue,
                        (a, b) -> a,
                        LinkedHashMap::new));
    }

    /** Suma de multas que se generarían hoy por los préstamos vencidos. */
    public synchronized BigDecimal multasPendientes(LocalDate hoy) {
        return prestamosVencidos(hoy).stream()
                .map(p -> p.multa(hoy))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public synchronized String nombreLibro(String isbn) {
        return libros.buscarPorId(isbn).map(Libro::getTitulo).orElse("(ISBN " + isbn + ")");
    }

    public synchronized String nombreSocio(int id) {
        return socios.buscarPorId(id).map(Socio::nombre).orElse("(socio #" + id + ")");
    }

    private static <T> int siguienteId(List<T> elementos, Function<T, Integer> id) {
        return elementos.stream().map(id).max(Integer::compare).orElse(0) + 1;
    }
}
