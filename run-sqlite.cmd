@echo off
setlocal
cd /d "%~dp0"
if not exist target\dayflow-0.1.0.jar call mvnw.cmd package || exit /b 1
java --enable-native-access=ALL-UNNAMED -Xmx384m -cp "target\dayflow-0.1.0.jar;target\lib\*" dayflow.Main --sqlite %*
exit /b %errorlevel%
