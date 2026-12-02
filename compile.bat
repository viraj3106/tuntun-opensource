@echo off
if "%~1"=="" (
    echo Usage: compile ^<file.tun^>
    exit /b 1
)
set FILE=%~1
if not exist "%FILE%" (
    if exist "examples\%FILE%" (
        set FILE=examples\%FILE%
    )
)
if not exist "out" mkdir out
powershell -NoProfile -Command "$files = Get-ChildItem -Recurse -Filter *.java src | ForEach-Object { $_.FullName }; javac -d out $files"
if %errorlevel% neq 0 exit /b %errorlevel%
java -cp out com.tuntun.cli.Main check "%FILE%"
if %errorlevel% neq 0 exit /b %errorlevel%
echo Compiled successfully. Ready to run %FILE%.
