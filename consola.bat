@echo off
REM Inicia BiblioTech en modo consola (menú en la terminal). Requiere JDK 17+.
REM Comparte la carpeta "datos" con la versión web.
chcp 65001 > nul
call mvnw.cmd -q compile
if errorlevel 1 exit /b 1
java -cp target\classes com.portafolio.biblioteca.Main %*
