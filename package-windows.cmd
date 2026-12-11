@echo off
setlocal
cd /d "%~dp0"
set "JP=jpackage"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" set "JP=%JAVA_HOME%\bin\jpackage.exe"
call "%~dp0build-offline.cmd" test || exit /b 1
if not exist native\publish\DayflowMedia.exe (call "%~dp0setup-media.cmd" || exit /b 1)
for %%D in (release-input dist) do if exist %%D rmdir /s /q %%D
mkdir release-input\native\publish
copy /y build\dayflow.jar release-input\ >nul || exit /b 1
copy /y native\publish\DayflowMedia.exe release-input\native\publish\ >nul || exit /b 1
"%JP%" --type app-image --name DAYFLOW --app-version 6.0.0 --vendor DAYFLOW --icon assets\dayflow.ico --input release-input --main-jar dayflow.jar --main-class dayflow.Main --add-modules java.desktop,java.net.http,java.sql,java.management,jdk.management,jdk.accessibility,jdk.charsets --java-options --enable-native-access=ALL-UNNAMED --java-options -Xmx384m --java-options -XX:+UseSerialGC --java-options -Dsun.java2d.d3d=false --dest dist || exit /b 1
mkdir dist\DAYFLOW\tools
copy /y tools\dayflow-control.ps1 dist\DAYFLOW\tools\ >nul
copy /y stop-dayflow.cmd dist\DAYFLOW\ >nul
copy /y diagnose.cmd dist\DAYFLOW\ >nul
copy /y LICENSE.txt dist\DAYFLOW\ >nul
copy /y README.md dist\DAYFLOW\ >nul
if not exist release mkdir release
powershell -NoProfile -ExecutionPolicy Bypass -File tools\make-release.ps1 || exit /b 1
if /i "%~1"=="installer" "%JP%" --type exe --name DAYFLOW-Setup-x64 --app-version 6.0.0 --app-image dist\DAYFLOW --win-menu --win-shortcut --win-per-user-install --dest release || (echo Installer needs WiX Toolset; the portable zip is ready. & exit /b 1)
exit /b 0
