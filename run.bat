@echo off
title Secure File Management System Runner
echo ========================================================
echo   Secure Multi-User Desktop File Management System
echo ========================================================
echo.
echo Select an option:
echo   [1] Start Full System (Server in new window + Client)
echo   [2] Start Server Only (Spring Boot - Port 8443)
echo   [3] Start Client Only (JavaFX Desktop UI)
echo.
set /p choice="Enter choice [1-3] (Default: 1): "

if "%choice%"=="" set choice=1
if "%choice%"=="1" goto full_system
if "%choice%"=="2" goto server_only
if "%choice%"=="3" goto client_only

echo Invalid choice. Starting full system...
goto full_system

:full_system
echo.
echo Starting Backend Server in a new window...
start "SecureFMS Backend Server" cmd /k "cd /d %~dp0FileManagementServer && mvn spring-boot:run"
echo Waiting 8 seconds for server to initialize...
timeout /t 8 /nobreak >nul
echo Starting Desktop Client...
cd /d "%~dp0FileManagementSystem"
mvn javafx:run
goto end

:server_only
echo Starting Backend Server...
cd /d "%~dp0FileManagementServer"
mvn spring-boot:run
goto end

:client_only
echo Starting Desktop Client...
cd /d "%~dp0FileManagementSystem"
mvn javafx:run
goto end

:end
pause

