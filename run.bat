@echo off
cd /d "%~dp0"
if exist "C:\Program Files\Java\jdk-21\bin\java.exe" (
  set "JAVA_HOME=C:\Program Files\Java\jdk-21"
  set "PATH=C:\Program Files\Java\jdk-21\bin;%PATH%"
)
where mvn >nul 2>nul
if errorlevel 1 (
  if exist "%USERPROFILE%\tools\apache-maven-3.9.16\bin\mvn.cmd" (
    set "PATH=%USERPROFILE%\tools\apache-maven-3.9.16\bin;%PATH%"
  ) else (
    echo Maven was not found. Install Maven and add it to PATH.
    pause
    exit /b 1
  )
)
mvn clean compile exec:java
pause
