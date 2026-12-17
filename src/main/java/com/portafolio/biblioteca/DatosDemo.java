package com.portafolio.biblioteca;

import com.portafolio.biblioteca.model.TipoSocio;
import com.portafolio.biblioteca.service.BibliotecaService;

import java.time.LocalDate;

/**
 * Datos de ejemplo para la primera ejecución (los usan la consola y la versión web).
 */
public final class DatosDemo {

    private DatosDemo() {
    }

    public static void cargar(BibliotecaService s, LocalDate hoy) {
        s.registrarLibro("978-0-13-468599-1", "Effective Java", "Joshua Bloch", 2018, "Programación", 3);
        s.registrarLibro("978-0-13-235088-4", "Clean Code", "Robert C. Martin", 2008, "Programación", 2);
        s.registrarLibro("978-0-201-63361-0", "Design Patterns", "Gamma, Helm, Johnson, Vlissides", 1994, "Programación", 1);
        s.registrarLibro("978-84-376-0494-7", "Cien años de soledad", "Gabriel García Márquez", 1967, "Novela", 4);
        s.registrarLibro("978-950-07-3008-2", "Ficciones", "Jorge Luis Borges", 1944, "Cuentos", 2);
        s.registrarLibro("978-84-206-5168-2", "Rayuela", "Julio Cortázar", 1963, "Novela", 2);

        s.registrarSocio("Ana Pérez", "ana.perez@mail.test", TipoSocio.PREMIUM);
        s.registrarSocio("Bruno Díaz", "bruno.diaz@mail.test", TipoSocio.ESTANDAR);
        s.registrarSocio("Carla Gómez", "carla.gomez@mail.test", TipoSocio.ESTANDAR);

        s.prestar("9780134685991", 1, hoy.minusDays(40));
        s.devolver(1, hoy.minusDays(20));
        s.prestar("9780134685991", 2, hoy.minusDays(20));   // vencido (estándar: 14 días)
        s.prestar("9788437604947", 1, hoy.minusDays(5));
        s.prestar("9780132350884", 3, hoy.minusDays(2));
        s.prestar("9780134685991", 3, hoy.minusDays(1));
    }
}
