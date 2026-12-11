@echo off
setlocal
rem Stops only DAYFLOW: asks it to exit, then ends its own process id if it does not answer.
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\dayflow-control.ps1" stop %*
exit /b %errorlevel%
