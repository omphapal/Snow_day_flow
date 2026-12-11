@echo off
setlocal
cd /d "%~dp0"
echo [1/4] Checking Java 25...
set "JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" set "JAVA=%JAVA_HOME%\bin\java.exe"
"%JAVA%" -version 2>&1 | findstr /r /c:"version .25" >nul || (echo   Java 25 was not found. Install JDK 25 and set JAVA_HOME. & exit /b 1)
echo [2/4] Building DAYFLOW and running tests...
call "%~dp0build-offline.cmd" test || (echo   Build or tests failed. & exit /b 1)
echo [3/4] Building the Windows media helper...
call "%~dp0setup-media.cmd" || echo   Skipped: DAYFLOW works without it, but the music widget will not.
echo [4/4] Checking files...
if not exist build\dayflow.jar (echo   build\dayflow.jar is missing. & exit /b 1)
echo.
echo Done. Run start-dayflow.cmd, then press Windows + D.
exit /b 0
