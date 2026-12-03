@echo off
set EXT_DIR=%USERPROFILE%\.vscode\extensions\tuntun-lang
echo Installing Tuntun VS Code Extension to %EXT_DIR%...
if not exist "%EXT_DIR%" mkdir "%EXT_DIR%"
xcopy /E /I /Y "%~dp0vscode-tuntun" "%EXT_DIR%" >nul
if %errorlevel% equ 0 (
    echo Installed! Restart or Reload VS Code, then select:
    echo   Preferences: File Icon Theme -^> Tuntun File Icons
) else (
    echo Installation failed.
    exit /b 1
)
