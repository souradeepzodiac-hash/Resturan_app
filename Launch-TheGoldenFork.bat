@echo off
setlocal
set JAVA_HOME=C:\Program Files\Java\jdk-21
set PATH=%JAVA_HOME%\bin;%PATH%
cd /d "%~dp0"
if exist "dist\TheGoldenFork\TheGoldenFork.exe" (
  start "" "dist\TheGoldenFork\TheGoldenFork.exe"
) else (
  java -jar "target\restaurant-management.jar"
)
endlocal
