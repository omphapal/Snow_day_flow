@echo off
call "%~dp0start-dayflow.cmd" --safe-mode %*
exit /b %errorlevel%
