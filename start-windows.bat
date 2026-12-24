@echo off
rem Starts the website and API at http://localhost:8080
cd /d "%~dp0backend"
call mvn spring-boot:run
pause
