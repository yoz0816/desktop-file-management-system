@echo off
title Connect Client to Online Server
echo ============================================
echo   SecureFMS - Connect to Online Server
echo ============================================
echo.
echo Current server.properties:
type "FileManagementSystem\src\main\resources\server.properties"
echo.
echo.
set /p SERVER_URL="Enter your online server URL (e.g. http://123.45.67.89:8443 or https://yourserver.com): "
if "%SERVER_URL%"=="" (
    echo No URL entered. Keeping current settings.
    goto end
)

echo server.url=%SERVER_URL%> "FileManagementSystem\src\main\resources\server.properties"
echo server.timeout=30000>> "FileManagementSystem\src\main\resources\server.properties"

echo.
echo [OK] server.properties updated to: %SERVER_URL%
echo Now rebuild and run the client:
echo   cd FileManagementSystem
echo   mvn javafx:run
echo.
:end
pause
