@echo off
REM ============================================================
REM  SecureFMS — Quick Launcher Script
REM  Double-click this file OR run from terminal to start app
REM ============================================================

echo.
echo  ========================================
echo   SecureFMS v1.0  -  Secure File Manager
echo  ========================================
echo.

REM Change to script directory
cd /d "%~dp0"

REM Check if compiled classes exist
if not exist "target\classes\com\filemanagement\App.class" (
    echo [INFO] First run detected - compiling project...
    call mvn compile -q
    if %ERRORLEVEL% NEQ 0 (
        echo [ERROR] Compilation failed. Check your Java and Maven setup.
        pause
        exit /b 1
    )
    echo [INFO] Compilation complete.
)

echo [INFO] Starting SecureFMS...
echo [INFO] Make sure MySQL is running on localhost:3306
echo.

if exist "target\SecureFMS-1.0.0-all.jar" (
    java --enable-native-access=ALL-UNNAMED -jar target\SecureFMS-1.0.0-all.jar
) else (
    call mvn org.openjfx:javafx-maven-plugin:0.0.8:run
)

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo [ERROR] Application exited with an error.
    echo [TIP]   Make sure MySQL service is running.
    echo [TIP]   Check src\main\resources\database.properties for DB credentials.
    pause
)
