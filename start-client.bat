@echo off
title Secure File Management System (JavaFX Client)
echo ========================================================
echo   Starting Secure File Management Client...
echo ========================================================

set SERVER_URL=%1
if "%SERVER_URL%"=="" (
    echo No server URL specified, defaulting to: http://localhost:8443
    echo Usage for remote computer: start-client.bat http://SERVER_IP:8443
    set SERVER_URL=http://localhost:8443
) else (
    echo Connecting to remote server: %SERVER_URL%
)

cd /d "%~dp0FileManagementSystem"
mvn javafx:run -Dserver.url=%SERVER_URL%
pause
