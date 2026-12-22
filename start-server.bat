@echo off
title Secure File Management Server (Spring Boot)
echo ========================================================
echo   Starting Secure File Management Server...
echo   Port: 8443 (HTTP/REST, WebSocket /ws, WebRTC Signaling)
echo ========================================================
cd /d "%~dp0FileManagementServer"
mvn spring-boot:run
pause
