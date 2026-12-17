@echo off
REM Inicia BiblioTech en modo web: http://localhost:8080  (requiere JDK 17+)
REM La primera vez descarga Maven y las dependencias automáticamente.
chcp 65001 > nul
echo Iniciando BiblioTech... abrí http://localhost:8080 cuando aparezca "Started BibliotecaWebApplication"
call mvnw.cmd -q spring-boot:run
