@echo off
title Deploy SecureFMS to Online Server
echo ================================================================
echo   SecureFMS - Build Production JAR for Server Deployment
echo ================================================================
echo.
echo Step 1: Building Spring Boot JAR...
cd /d "%~dp0FileManagementServer"
mvn clean package -DskipTests -Pproduction
if errorlevel 1 (
    echo [ERROR] Build failed! Check error messages above.
    pause
    exit /b 1
)
echo.
echo [OK] JAR built: target\file-management-server-*.jar
echo.
echo Step 2: JAR is ready to deploy.
echo.
echo Upload this JAR to your server, then run:
echo   java -jar file-management-server-1.0.0.jar
echo.
echo Or use Docker:
echo   docker-compose up -d --build
echo.
pause
