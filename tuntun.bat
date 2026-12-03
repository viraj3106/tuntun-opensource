@echo off
if "%~1"=="" (
    echo Usage: tuntun ^<compile^|run^> ^<file.tun^>
    exit /b 1
)
if "%~1"=="repl" (
    java -jar "%~dp0tuntun.jar" repl
    exit /b %errorlevel%
)
if "%~2"=="" (
    echo Usage: tuntun ^<compile^|run^> ^<file.tun^>
    exit /b 1
)
set CMD=%~1
set FILE=%~2
if not exist "%FILE%" (
    if exist "examples\%FILE%" (
        set FILE=examples\%FILE%
    )
)
if "%CMD%"=="compile" (
    java -jar "%~dp0tuntun.jar" check "%FILE%"
    if %errorlevel% equ 0 echo Compiled successfully: %FILE%
) else if "%CMD%"=="run" (
    java -jar "%~dp0tuntun.jar" run "%FILE%"
) else (
    echo Unknown command: %CMD%. Use 'compile' or 'run'.
    exit /b 1
)
