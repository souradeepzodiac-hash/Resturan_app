@echo off
setlocal
cd /d "%~dp0.."

if exist "C:\Program Files\Java\jdk-21\bin\java.exe" (
  set "JAVA_HOME=C:\Program Files\Java\jdk-21"
) else if exist "C:\Program Files\Java\jdk-20\bin\java.exe" (
  set "JAVA_HOME=C:\Program Files\Java\jdk-20"
)

if not defined JAVA_HOME (
  echo JAVA_HOME is not set and JDK 21 was not found.
  exit /b 1
)

set "PATH=%JAVA_HOME%\bin;%PATH%"
set "MVN=C:\Program Files\NetBeans-18\netbeans\java\maven\bin\mvn.cmd"

if not exist "target\restaurant-management.jar" (
  echo Building...
  call "%MVN%" -DskipTests package
  if errorlevel 1 exit /b 1
)

java -jar "target\restaurant-management.jar"
endlocal
