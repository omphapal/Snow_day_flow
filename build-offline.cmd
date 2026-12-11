@echo off
setlocal
cd /d "%~dp0"
set "JAVAC=javac" & set "JAR=jar" & set "JAVA=java"
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\javac.exe" (
 set "JAVAC=%JAVA_HOME%\bin\javac.exe"
 set "JAR=%JAVA_HOME%\bin\jar.exe"
 set "JAVA=%JAVA_HOME%\bin\java.exe"
)
if exist build\classes rmdir /s /q build\classes
mkdir build\classes || exit /b 1
"%JAVAC%" -encoding UTF-8 --release 25 -d build\classes src\main\java\dayflow\*.java || exit /b 1
>build\manifest.txt echo Main-Class: dayflow.Main
>>build\manifest.txt echo Enable-Native-Access: ALL-UNNAMED
"%JAR%" --create --file build\dayflow.jar --manifest build\manifest.txt -C build\classes . -C src\main\resources . || (echo Could not write build\dayflow.jar. Run stop-dayflow.cmd first if DAYFLOW is open. & exit /b 1)
if /i not "%~1"=="test" exit /b 0
if exist build\test rmdir /s /q build\test
mkdir build\test
"%JAVAC%" -encoding UTF-8 --release 25 -cp build\classes -d build\test src\test\java\dayflow\*.java || exit /b 1
for %%T in (SelfTest DesktopTest) do "%JAVA%" --enable-native-access=ALL-UNNAMED -Djava.awt.headless=true -cp "build\test;build\classes;src\main\resources" dayflow.%%T || exit /b 1
exit /b 0
