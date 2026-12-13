@echo off
chcp 65001 >nul
cd /d "%~dp0"
if not exist "out\classes\orbita\Main.class" (
    powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0build.ps1"
    if errorlevel 1 (
        pause
        exit /b 1
    )
)
java -Dfile.encoding=UTF-8 -cp "out\classes;lib\*" orbita.Main %*
if errorlevel 1 pause
