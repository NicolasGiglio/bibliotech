# ---------- Etapa 1: compilar con Maven ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Primero solo el pom: Docker cachea las dependencias si el código cambia pero el pom no
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src src
# Los tests corren en GitHub Actions; acá solo se empaqueta
RUN mvn -q -B package -DskipTests

# ---------- Etapa 2: imagen liviana solo con el JRE ----------
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --create-home bibliotech
COPY --from=build /app/target/bibliotech-*.jar app.jar
RUN mkdir -p /app/datos && chown -R bibliotech /app
USER bibliotech

# Ajustes de memoria para instancias chicas (512 MB)
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:TieredStopAtLevel=1"
ENV BIBLIOTECA_DATOS=/app/datos
EXPOSE 8080
CMD ["java", "-jar", "app.jar"]
