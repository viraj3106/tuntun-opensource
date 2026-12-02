@echo off
if "%~1"=="" (
    echo Usage: run ^<file.tun^>
    exit /b 1
)
set FILE=%~1
if not exist "%FILE%" (
    if exist "examples\%FILE%" (
        set FILE=examples\%FILE%
    )
)
if not exist "out" (
    call compile.bat "%FILE%"
    if %errorlevel% neq 0 exit /b %errorlevel%
)
java -cp out com.tuntun.cli.Main run "%FILE%"
