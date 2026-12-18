# 📚 BiblioTech — Gestión de biblioteca (Java + Spring Boot)

Sistema para administrar el catálogo, los socios y los préstamos de una biblioteca, con reglas de negocio reales: límites por tipo de socio, vencimientos y multas por atraso.

Se puede usar de dos formas que comparten **la misma lógica de negocio y los mismos datos**:

- **Modo web:** API REST con Spring Boot + panel web + documentación interactiva (Swagger).
- **Modo consola:** menú interactivo en la terminal.

[![CI](https://github.com/NicolasGiglio/bibliotech/actions/workflows/ci.yml/badge.svg)](https://github.com/NicolasGiglio/bibliotech/actions/workflows/ci.yml)

🔗 **Demo online:** https://bibliotech-nicolasgiglio.onrender.com · [API (Swagger)](https://bibliotech-nicolasgiglio.onrender.com/swagger-ui.html)

**Stack:** Java 17 · Spring Boot 3.5 · Bean Validation · springdoc-openapi (Swagger UI) · JUnit 5 · MockMvc · Maven · JavaScript · HTML5 · CSS3

![Panel](docs/panel.png)

## ✨ Funcionalidades

- **Panel** con indicadores (ejemplares disponibles, préstamos activos y vencidos, multas pendientes) y ranking de libros más prestados.
- **Catálogo** con búsqueda en vivo y **validación de ISBN-13** (dígito verificador).
- **Socios** Estándar (3 libros / 14 días) y Premium (6 libros / 30 días).
- **Préstamos** con reglas: sin stock, límite por socio, libro repetido y **bloqueo si el socio tiene préstamos vencidos**.
- **Devoluciones** con cálculo automático de **multa** ($ 500 por día de atraso, con `BigDecimal`).
- **Documentación de la API** generada automáticamente en `/swagger-ui.html`.
- Persistencia en archivos CSV, que se guardan después de cada operación.

## 🏗️ Arquitectura

```
src/main/java/com/portafolio/biblioteca/
├── model/          Libro, Socio (record), Prestamo, TipoSocio (enum con reglas)
├── repository/     Repositorio<T, ID> genérico + implementación en memoria
├── persistence/    AlmacenCsv: guarda y carga los datos
├── service/        BibliotecaService: reglas de negocio + excepciones
├── ui/             ConsolaUI: menú de la terminal
├── Main.java       Entrada del modo consola
└── web/            ← capa web (lo único que depende de Spring)
    ├── BibliotecaWebApplication.java
    ├── config/     Beans de Spring que conectan el dominio
    ├── controller/ Controladores REST + manejo de errores centralizado
    └── dto/        Records de entrada/salida con Bean Validation
src/main/resources/static/   Panel web (HTML, CSS y JavaScript puro)
```

**Decisión clave:** el dominio (`model`, `service`, `repository`) **no depende de Spring**. La capa `web` lo conecta mediante una clase `@Configuration`. Por eso el mismo código sirve para la consola y para la API, y se podría cambiar el framework sin tocar las reglas de negocio.

Otros conceptos aplicados: POO e inmutabilidad, genéricos, patrón Repository, inyección de dependencias, DTOs con `record`, Streams y Collectors, `Optional`, `java.time` con `Clock` inyectable (las fechas se pueden testear), métodos `synchronized` para operaciones concurrentes en la web.

## 📡 API REST

| Método | Ruta | Descripción |
|---|---|---|
| GET | `/api/libros?q=` | Catálogo (búsqueda opcional) |
| GET | `/api/libros/{isbn}` | Detalle de un libro |
| POST | `/api/libros` | Alta de libro (si el ISBN existe, suma ejemplares) |
| GET | `/api/socios` | Socios con sus préstamos activos |
| GET | `/api/socios/{id}` | Detalle de un socio |
| POST | `/api/socios` | Alta de socio |
| GET | `/api/prestamos?estado=ACTIVO\|VENCIDO\|DEVUELTO` | Préstamos con días de atraso y multa |
| POST | `/api/prestamos` | Nuevo préstamo |
| POST | `/api/prestamos/{id}/devolucion` | Devolución con cálculo de multa |
| GET | `/api/estadisticas` | Indicadores del panel |

Errores con formato uniforme: **400** (datos inválidos, con detalle por campo), **404** (no existe), **409** (se viola una regla de negocio).

```json
{ "status": 409, "error": "Conflict", "mensaje": "Bruno Díaz tiene préstamos vencidos sin devolver" }
```

## 🧪 Tests

**38 tests** con JUnit 5:
- 24 de dominio y persistencia (`@Nested`, `@ParameterizedTest`, `@TempDir`).
- 14 de integración de la API con **MockMvc**, un reloj fijo y una carpeta de datos temporal.

```bash
mvnw test
```

## 🚀 Ejecución

Requiere **JDK 17+**. No hace falta instalar Maven: el proyecto incluye **Maven Wrapper** (`mvnw`), que lo descarga solo la primera vez.

```bash
# Modo web  →  http://localhost:8080   (Swagger: http://localhost:8080/swagger-ui.html)
iniciar-web.bat            # o: mvnw spring-boot:run

# Modo consola
consola.bat

# Generar el .jar ejecutable
mvnw package
java -jar target/bibliotech-2.0.0.jar
```

En la primera ejecución se cargan datos de ejemplo; después todo se guarda en la carpeta `datos/`.

## ☁️ Desplegar en Render

El repositorio incluye `render.yaml` y un `Dockerfile`, así que se publica con un clic en el plan gratuito de Render:

[![Deploy to Render](https://render.com/images/deploy-to-render-button.svg)](https://render.com/deploy?repo=https://github.com/NicolasGiglio/bibliotech)

> En el plan gratuito el servicio se suspende tras 15 minutos sin visitas: el primer acceso puede tardar alrededor de un minuto. Los datos son de demostración y se reinician con cada arranque.
