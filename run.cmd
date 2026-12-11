@echo off
rem Opens the DAYFLOW desktop together with the Studio window.
call "%~dp0start-dayflow.cmd" --studio %*
exit /b %errorlevel%
