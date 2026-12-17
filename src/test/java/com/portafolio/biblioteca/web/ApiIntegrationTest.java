package com.portafolio.biblioteca.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests de integración de la API: levantan el contexto completo de Spring con un reloj fijo
 * (1 de marzo de 2026) y una carpeta de datos temporal. Cada test usa sus propios datos
 * para no depender del orden de ejecución.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiIntegrationTest {

    private static final LocalDate HOY = LocalDate.of(2026, 3, 1);
    private static final Path CARPETA_DATOS = crearCarpetaTemporal();

    @Autowired
    private MockMvc mvc;

    @TestConfiguration
    static class RelojFijo {
        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(HOY.atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        }
    }

    @DynamicPropertySource
    static void propiedades(DynamicPropertyRegistry registro) {
        registro.add("biblioteca.datos", CARPETA_DATOS::toString);
    }

    // ------------------------------------------------------------- libros

    @Test
    void buscaLibrosPorAutor() throws Exception {
        mvc.perform(get("/api/libros").param("q", "borges"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].titulo").value("Ficciones"));
    }

    @Test
    void registraLibroYLoDevuelvePorIsbn() throws Exception {
        postJson("/api/libros", """
                {"isbn":"978-0-596-00712-6","titulo":"Head First Design Patterns","autor":"Freeman","anio":2004,
                 "genero":"Programación","ejemplares":2}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isbn").value("9780596007126"))
                .andExpect(jsonPath("$.ejemplaresDisponibles").value(2));

        mvc.perform(get("/api/libros/9780596007126"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.autor").value("Freeman"));
    }

    @Test
    void validaCamposDelLibro() throws Exception {
        postJson("/api/libros", """
                {"isbn":"","titulo":"","autor":"X","anio":3000,"ejemplares":0}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.isbn").exists())
                .andExpect(jsonPath("$.campos.titulo").exists())
                .andExpect(jsonPath("$.campos.anio").value("Año inválido"))
                .andExpect(jsonPath("$.campos.ejemplares").exists());
    }

    @Test
    void rechazaIsbnConDigitoVerificadorIncorrecto() throws Exception {
        postJson("/api/libros", """
                {"isbn":"9780596007120","titulo":"T","autor":"A","anio":2000,"ejemplares":1}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("ISBN inválido")));
    }

    @Test
    void libroInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/api/libros/9780000000002"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    // ------------------------------------------------------------- socios

    @Test
    void noPermiteEmailDeSocioRepetido() throws Exception {
        postJson("/api/socios", """
                {"nombre":"Otra Ana","email":"ANA.PEREZ@mail.test","tipo":"ESTANDAR"}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("Ya existe")));
    }

    @Test
    void validaEmailYTipoDeSocio() throws Exception {
        postJson("/api/socios", """
                {"nombre":"Pepe","email":"sin-arroba","tipo":"ESTANDAR"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.email").value("Email inválido"));

        postJson("/api/socios", """
                {"nombre":"Pepe","email":"pepe@mail.test","tipo":"VIP"}""")
                .andExpect(status().isBadRequest());
    }

    @Test
    void registrarSocioLoGuardaEnDisco() throws Exception {
        postJson("/api/socios", """
                {"nombre":"Persistido","email":"persistido@mail.test","tipo":"PREMIUM"}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.maxPrestamos").value(6));

        assertThat(Files.readString(CARPETA_DATOS.resolve("socios.csv"))).contains("persistido@mail.test");
    }

    // ------------------------------------------------------------- préstamos

    @Test
    void listaVencidosConDiasDeAtrasoYMulta() throws Exception {
        // Datos demo: Bruno (estándar, 14 días) se llevó Effective Java hace 20 días -> 6 días de atraso
        mvc.perform(get("/api/prestamos").param("estado", "VENCIDO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].socio").value("Bruno Díaz"))
                .andExpect(jsonPath("$[0].diasAtraso").value(6))
                .andExpect(jsonPath("$[0].multa").value(3000.0));
    }

    @Test
    void noPrestaASocioConVencidos() throws Exception {
        postJson("/api/prestamos", """
                {"isbn":"9789500730082","socioId":2}""")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("vencidos")));
    }

    @Test
    void flujoCompletoDePrestamoYDevolucion() throws Exception {
        postJson("/api/libros", """
                {"isbn":"978-1-4919-5045-6","titulo":"Libro de flujo","autor":"Autor","anio":2020,"ejemplares":1}""")
                .andExpect(status().isCreated());
        int lector = idDe(postJson("/api/socios", """
                {"nombre":"Lector Premium","email":"lector@mail.test","tipo":"PREMIUM"}"""));
        int otro = idDe(postJson("/api/socios", """
                {"nombre":"Otro Lector","email":"otro@mail.test","tipo":"ESTANDAR"}"""));

        String prestamo = postJson("/api/prestamos", "{\"isbn\":\"9781491950456\",\"socioId\":" + lector + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACTIVO"))
                .andExpect(jsonPath("$.fechaVencimiento").value(HOY.plusDays(30).toString()))
                .andReturn().getResponse().getContentAsString();
        int prestamoId = Integer.parseInt(prestamo.replaceAll(".*?\"id\":(\\d+).*", "$1"));

        // Era el único ejemplar
        postJson("/api/prestamos", "{\"isbn\":\"9781491950456\",\"socioId\":" + otro + "}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensaje").value(containsString("No hay ejemplares")));

        mvc.perform(post("/api/prestamos/" + prestamoId + "/devolucion"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.multa").value(0))
                .andExpect(jsonPath("$.prestamo.estado").value("DEVUELTO"));

        mvc.perform(post("/api/prestamos/" + prestamoId + "/devolucion"))
                .andExpect(status().isConflict());
    }

    @Test
    void prestamoConDatosFaltantesDevuelve400() throws Exception {
        postJson("/api/prestamos", "{}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.isbn").exists())
                .andExpect(jsonPath("$.campos.socioId").exists());
    }

    // ------------------------------------------------------------- panel y documentación

    @Test
    void estadisticasIncluyenRanking() throws Exception {
        mvc.perform(get("/api/estadisticas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulos").value(greaterThanOrEqualTo(6)))
                .andExpect(jsonPath("$.prestamosVencidos").value(greaterThanOrEqualTo(1)))
                .andExpect(jsonPath("$.masPrestados[0].titulo").value("Effective Java"));
    }

    @Test
    void sirveElPanelWebYLaDocumentacion() throws Exception {
        mvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("BiblioTech")));
        mvc.perform(get("/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("BiblioTech API"))
                .andExpect(jsonPath("$.tags[*].name", hasItem("Préstamos")));
    }

    // ------------------------------------------------------------- helpers

    private ResultActions postJson(String url, String json) throws Exception {
        return mvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private static int idDe(ResultActions resultado) throws Exception {
        String json = resultado.andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return Integer.parseInt(json.replaceAll(".*?\"id\":(\\d+).*", "$1"));
    }

    private static Path crearCarpetaTemporal() {
        try {
            Path carpeta = Files.createTempDirectory("bibliotech-test");
            carpeta.toFile().deleteOnExit();
            return carpeta;
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
