@echo off
setlocal
cd /d "%~dp0"
where dotnet >nul 2>nul || (echo The .NET SDK is needed to build the music helper. & exit /b 1)
dotnet publish native\DayflowMedia\DayflowMedia.csproj -c Release -r win-x64 --self-contained true -p:PublishSingleFile=true -p:EnableCompressionInSingleFile=true -p:DebugType=none -o native\publish -v quiet --nologo || exit /b 1
exit /b 0
