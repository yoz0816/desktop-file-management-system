# ============================================================
#  SecureFMS — Quick Launcher Script for PowerShell
#  Run with: .\run  or  .\run.ps1
# ============================================================

Write-Host ""
Write-Host " ========================================" -ForegroundColor Cyan
Write-Host "  SecureFMS v1.0 - Secure Desktop FMS    " -ForegroundColor Cyan
Write-Host " ========================================" -ForegroundColor Cyan
Write-Host ""

Set-Location $PSScriptRoot

if (-not (Test-Path "target\classes\com\filemanagement\App.class")) {
    Write-Host "[INFO] Compiling project..." -ForegroundColor Yellow
    mvn compile -q
    if ($LASTEXITCODE -ne 0) {
        Write-Host "[ERROR] Compilation failed." -ForegroundColor Red
        Exit $LASTEXITCODE
    }
    Write-Host "[INFO] Compilation successful." -ForegroundColor Green
}

if (Test-Path "target\SecureFMS-1.0.0-all.jar") {
    java --enable-native-access=ALL-UNNAMED -jar target\SecureFMS-1.0.0-all.jar
} else {
    mvn org.openjfx:javafx-maven-plugin:0.0.8:run
}
