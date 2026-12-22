z@echo off
title Push Secure File Management System to GitHub
echo ========================================================
echo   Configuring and Pushing to:
echo   https://github.com/yoni90m/fileManagement-System.git
echo ========================================================
echo.

cd /d "%~dp0"

echo [1/6] Removing nested .git folders so all source files are tracked...
if exist "FileManagementServer\.git" rmdir /s /q "FileManagementServer\.git"
if exist "FileManagementSystem\.git" rmdir /s /q "FileManagementSystem\.git"

echo [2/6] Clearing old index locks and submodule pointers...
if exist ".git\index.lock" del /f /q ".git\index.lock"
git rm --cached -f FileManagementServer >nul 2>&1
git rm --cached -f FileManagementSystem >nul 2>&1

echo [3/6] Setting remote URL to https://github.com/yoni90m/fileManagement-System.git ...
git remote set-url origin https://github.com/yoni90m/fileManagement-System.git 2>nul || git remote add origin https://github.com/yoni90m/fileManagement-System.git

echo [4/6] Staging all files...
git add .

echo [5/6] Committing source files...
git commit -m "Upload complete File Management System project"

echo [6/6] Pushing to GitHub (main branch)...
git branch -M main
git push -u origin main

if %ERRORLEVEL% NEQ 0 (
    echo.
    echo ========================================================
    echo [NOTICE] If the remote repository already contains files (e.g., README),
    echo you may need to force push. Attempting with --force...
    echo ========================================================
    git push -u origin main --force
)

echo.
echo ========================================================
echo   Done! Check your repository at:
echo   https://github.com/yoni90m/fileManagement-System
echo ========================================================
pause
