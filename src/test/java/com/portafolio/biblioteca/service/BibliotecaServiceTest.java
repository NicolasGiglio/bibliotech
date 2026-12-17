package com.portafolio.biblioteca.service;

import com.portafolio.biblioteca.model.Libro;
import com.portafolio.biblioteca.model.Prestamo;
import com.portafolio.biblioteca.model.Socio;
import com.portafolio.biblioteca.model.TipoSocio;
import com.portafolio.biblioteca.repository.RepositorioEnMemoria;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BibliotecaServiceTest {

    private static final String EFFECTIVE_JAVA = "9780134685991";
    private static final String CLEAN_CODE = "9780132350884";
    private static final LocalDate HOY = LocalDate.of(2026, 3, 1);

    private BibliotecaService servicio;
    private Socio estandar;
    private Socio premium;

    @BeforeEach
    void setUp() {
        servicio = new BibliotecaService(
                new RepositorioEnMemoria<>(Libro::getIsbn),
                new RepositorioEnMemoria<>(Socio::id),
                new RepositorioEnMemoria<>(Prestamo::getId));
        servicio.registrarLibro(EFFECTIVE_JAVA, "Effective Java", "Joshua Bloch", 2018, "Programación", 2);
        servicio.registrarLibro(CLEAN_CODE, "Clean Code", "Robert C. Martin", 2008, "Programación", 1);
        estandar = servicio.registrarSocio("Bruno", "bruno@mail.test", TipoSocio.ESTANDAR);
        premium = servicio.registrarSocio("Ana", "ana@mail.test", TipoSocio.PREMIUM);
    }

    @Nested
    @DisplayName("Libros")
    class Libros {

        @ParameterizedTest
        @ValueSource(strings = {"9780134685991", "978-0-13-468599-1", "978 0 13 468599 1"})
        void aceptaIsbnValidoConDistintosFormatos(String isbn) {
            assertTrue(Libro.esIsbnValido(isbn));
        }

        @ParameterizedTest
        @ValueSource(strings = {"9780134685990", "123", "abcdefghijklm", ""})
        void rechazaIsbnInvalido(String isbn) {
            assertFalse(Libro.esIsbnValido(isbn));
        }

        @Test
        void registrarIsbnExistenteSumaEjemplares() {
            Libro libro = servicio.registrarLibro("978-0-13-468599-1", "x", "y", 2018, "", 3);
            assertEquals(5, libro.getEjemplaresTotales());
            assertEquals(2, servicio.listarLibros().size());
        }

        @Test
        void buscaPorAutorSinDistinguirMayusculas() {
            List<Libro> resultado = servicio.buscarLibros("BLOCH");
            assertEquals(1, resultado.size());
            assertEquals("Effective Java", resultado.get(0).getTitulo());
        }
    }

    @Nested
    @DisplayName("Socios")
    class Socios {

        @Test
        void noPermiteEmailDuplicado() {
            assertThrows(BibliotecaException.class,
                    () -> servicio.registrarSocio("Otro", "BRUNO@mail.test", TipoSocio.ESTANDAR));
        }

        @Test
        void validaFormatoDeEmail() {
            assertThrows(IllegalArgumentException.class,
                    () -> servicio.registrarSocio("Otro", "sin-arroba", TipoSocio.ESTANDAR));
        }

        @Test
        void asignaIdsCorrelativos() {
            assertEquals(1, estandar.id());
            assertEquals(2, premium.id());
        }
    }

    @Nested
    @DisplayName("Préstamos")
    class Prestamos {

        @Test
        void prestarDescuentaEjemplarYCalculaVencimientoSegunTipo() {
            Prestamo p1 = servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY);
            Prestamo p2 = servicio.prestar(CLEAN_CODE, premium.id(), HOY);

            assertEquals(HOY.plusDays(14), p1.getFechaVencimiento());
            assertEquals(HOY.plusDays(30), p2.getFechaVencimiento());
            assertEquals(1, servicio.buscarLibros("Effective").get(0).getEjemplaresDisponibles());
        }

        @Test
        void noPrestaSinEjemplaresDisponibles() {
            servicio.prestar(CLEAN_CODE, estandar.id(), HOY);
            BibliotecaException ex = assertThrows(BibliotecaException.class,
                    () -> servicio.prestar(CLEAN_CODE, premium.id(), HOY));
            assertTrue(ex.getMessage().contains("No hay ejemplares"));
        }

        @Test
        void noPrestaDosVecesElMismoLibroAlMismoSocio() {
            servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY);
            assertThrows(BibliotecaException.class, () -> servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY));
        }

        @Test
        void respetaMaximoDePrestamosSimultaneos() {
            for (int i = 0; i < 3; i++) {
                String isbn = generarIsbn(i);
                servicio.registrarLibro(isbn, "Libro " + i, "Autor", 2020, "", 1);
                servicio.prestar(isbn, estandar.id(), HOY);
            }
            BibliotecaException ex = assertThrows(BibliotecaException.class,
                    () -> servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY));
            assertTrue(ex.getMessage().contains("máximo"));
        }

        @Test
        void bloqueaNuevosPrestamosSiHayVencidos() {
            servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY);
            LocalDate despuesDelVencimiento = HOY.plusDays(15);
            assertThrows(BibliotecaException.class,
                    () -> servicio.prestar(CLEAN_CODE, estandar.id(), despuesDelVencimiento));
        }

        @Test
        void devolucionATiempoNoGeneraMulta() {
            Prestamo p = servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY);
            assertEquals(0, servicio.devolver(p.getId(), HOY.plusDays(14)).signum());
            assertEquals(2, servicio.buscarLibros("Effective").get(0).getEjemplaresDisponibles());
        }

        @Test
        void devolucionTardiaCobraMultaPorDia() {
            Prestamo p = servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY);
            BigDecimal multa = servicio.devolver(p.getId(), HOY.plusDays(14 + 3));
            assertEquals(0, new BigDecimal("1500.00").compareTo(multa));
        }

        @Test
        void noSePuedeDevolverDosVeces() {
            Prestamo p = servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY);
            servicio.devolver(p.getId(), HOY);
            assertThrows(BibliotecaException.class, () -> servicio.devolver(p.getId(), HOY));
        }

        @Test
        void listaVencidosYSumaMultasPendientes() {
            servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY);            // vence día 14
            servicio.prestar(CLEAN_CODE, premium.id(), HOY);                 // vence día 30
            LocalDate dia20 = HOY.plusDays(20);

            assertEquals(1, servicio.prestamosVencidos(dia20).size());
            assertEquals(0, new BigDecimal("3000.00").compareTo(servicio.multasPendientes(dia20)));
        }

        @Test
        void rankingDeMasPrestados() {
            Prestamo p = servicio.prestar(EFFECTIVE_JAVA, estandar.id(), HOY);
            servicio.devolver(p.getId(), HOY.plusDays(1));
            servicio.prestar(EFFECTIVE_JAVA, premium.id(), HOY.plusDays(2));
            servicio.prestar(CLEAN_CODE, estandar.id(), HOY.plusDays(2));

            var ranking = servicio.masPrestados(5);
            assertEquals("Effective Java", ranking.keySet().iterator().next().getTitulo());
            assertEquals(2L, ranking.values().iterator().next());
        }
    }

    /** Genera un ISBN-13 válido (con dígito verificador correcto) para tests. */
    private static String generarIsbn(int n) {
        String base = String.format("978000000%03d", n);
        int suma = 0;
        for (int i = 0; i < 12; i++) {
            suma += (base.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
        }
        return base + (10 - suma % 10) % 10;
    }
}
