package com.portafolio.biblioteca.persistence;

import com.portafolio.biblioteca.model.Libro;
import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.model.Socio;
import com.portafolio.biblioteca.model.TipoSocio;
import com.portafolio.biblioteca.repository.Repositorio;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Guarda y carga los repositorios en archivos CSV (separador ';', campos entre comillas si hace falta).
 */
public class AlmacenCsv {

    private static final char SEP = ';';
    private final Path carpeta;

    public AlmacenCsv(Path carpeta) {
        this.carpeta = carpeta;
    }

    public boolean hayDatos() {
        return Files.exists(carpeta.resolve("libros.csv"));
    }

    // ------------------------------------------------------------- guardar

    public void guardarTodo(Repositorio<Libro, String> libros, Repositorio<Socio, Integer> socios,
                            Repositorio<Prestamo, Integer> prestamos) {
        escribir("libros.csv", libros.listar(), l -> List.of(
                l.getIsbn(), l.getTitulo(), l.getAutor(), String.valueOf(l.getAnio()), l.getGenero(),
                String.valueOf(l.getEjemplaresTotales()), String.valueOf(l.getEjemplaresDisponibles())));
        escribir("socios.csv", socios.listar(), s -> List.of(
                String.valueOf(s.id()), s.nombre(), s.email(), s.tipo().name()));
        escribir("prestamos.csv", prestamos.listar(), p -> List.of(
                String.valueOf(p.getId()), p.getIsbn(), String.valueOf(p.getSocioId()),
                p.getFechaPrestamo().toString(), p.getFechaVencimiento().toString(),
                p.getFechaDevolucion().map(LocalDate::toString).orElse("")));
    }

    private <T> void escribir(String archivo, List<T> elementos, Function<T, List<String>> aCampos) {
        try {
            Files.createDirectories(carpeta);
            List<String> lineas = elementos.stream()
                    .map(e -> aCampos.apply(e).stream().map(AlmacenCsv::escapar)
                            .collect(Collectors.joining(String.valueOf(SEP))))
                    .toList();
            Files.write(carpeta.resolve(archivo), lineas, StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo guardar " + archivo, ex);
        }
    }

    // ------------------------------------------------------------- cargar

    public void cargarTodo(Repositorio<Libro, String> libros, Repositorio<Socio, Integer> socios,
                           Repositorio<Prestamo, Integer> prestamos) {
        for (List<String> c : leer("libros.csv")) {
            libros.guardar(new Libro(c.get(0), c.get(1), c.get(2), Integer.parseInt(c.get(3)), c.get(4),
                    Integer.parseInt(c.get(5)), Integer.parseInt(c.get(6))));
        }
        for (List<String> c : leer("socios.csv")) {
            socios.guardar(new Socio(Integer.parseInt(c.get(0)), c.get(1), c.get(2), TipoSocio.valueOf(c.get(3))));
        }
        for (List<String> c : leer("prestamos.csv")) {
            prestamos.guardar(new Prestamo(Integer.parseInt(c.get(0)), c.get(1), Integer.parseInt(c.get(2)),
                    LocalDate.parse(c.get(3)), LocalDate.parse(c.get(4)),
                    c.get(5).isEmpty() ? null : LocalDate.parse(c.get(5))));
        }
    }

    private List<List<String>> leer(String archivo) {
        Path ruta = carpeta.resolve(archivo);
        if (!Files.exists(ruta)) return List.of();
        try {
            return Files.readAllLines(ruta, StandardCharsets.UTF_8).stream()
                    .filter(l -> !l.isBlank())
                    .map(AlmacenCsv::parsearLinea)
                    .toList();
        } catch (IOException ex) {
            throw new UncheckedIOException("No se pudo leer " + archivo, ex);
        }
    }

    // ------------------------------------------------------------- formato CSV

    static String escapar(String campo) {
        if (campo.indexOf(SEP) >= 0 || campo.indexOf('"') >= 0) {
            return '"' + campo.replace("\"", "\"\"") + '"';
        }
        return campo;
    }

    /** Parser simple con soporte de comillas y comillas dobles escapadas. */
    static List<String> parsearLinea(String linea) {
        List<String> campos = new ArrayList<>();
        StringBuilder actual = new StringBuilder();
        boolean entreComillas = false;
        for (int i = 0; i < linea.length(); i++) {
            char c = linea.charAt(i);
            if (entreComillas) {
                if (c == '"' && i + 1 < linea.length() && linea.charAt(i + 1) == '"') {
                    actual.append('"');
                    i++;
                } else if (c == '"') {
                    entreComillas = false;
                } else {
                    actual.append(c);
                }
            } else if (c == '"') {
                entreComillas = true;
            } else if (c == SEP) {
                campos.add(actual.toString());
                actual.setLength(0);
            } else {
                actual.append(c);
            }
        }
        campos.add(actual.toString());
        return campos;
    }
}
