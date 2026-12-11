@echo off
setlocal
cd /d "%~dp0"
if not exist build\dayflow.jar (call "%~dp0setup.cmd" || (pause & exit /b 1))
set "JAVA=javaw.exe"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javaw.exe" set "JAVA=%JAVA_HOME%\bin\javaw.exe"
start "" "%JAVA%" -Xmx384m -XX:+UseSerialGC -Dsun.java2d.d3d=false -jar "%~dp0build\dayflow.jar" %*
exit /b 0
