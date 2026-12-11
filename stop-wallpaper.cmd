@echo off
call "%~dp0stop-dayflow.cmd" %*
exit /b %errorlevel%
