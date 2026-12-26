@echo off
cd /d "%~dp0backend"
if not exist "src\main\resources\application-dev.properties" (
  echo [!] Missing backend\src\main\resources\application-dev.properties
  echo     Copy application-dev.properties.example to application-dev.properties
  echo     and set your MySQL password, JWT_SECRET, and SEED_ADMIN_PASSWORD first.
  pause
  exit /b 1
)
"%~dp0.tools\apache-maven-3.9.9\bin\mvn.cmd" spring-boot:run
pause
