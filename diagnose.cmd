@echo off
setlocal
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\dayflow-control.ps1" diagnose %*
exit /b %errorlevel%
