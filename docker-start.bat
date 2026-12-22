@echo off
title Secure File Management System (Docker Runner)
echo ========================================================
echo   Starting Backend + Database with Docker Compose...
echo ========================================================
echo.

docker compose up --build -d

if %ERRORLEVEL% NEQ 0 (
    echo [ERROR] Failed to start Docker containers.
    echo Please ensure Docker Desktop is installed and running.
    pause
    exit /b %ERRORLEVEL%
)

echo.
echo ========================================================
echo   Services are up and running!
echo   - MySQL Database:  localhost:3306
echo   - Backend Server:  http://localhost:8443
echo ========================================================
echo.
echo Launching JavaFX Desktop Client...
timeout /t 5 /nobreak >nul

cd /d "%~dp0FileManagementSystem"
mvn javafx:run
pause
