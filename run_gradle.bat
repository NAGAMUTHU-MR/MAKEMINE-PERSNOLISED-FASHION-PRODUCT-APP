@echo off
setlocal

:: Set JAVA_HOME to the detected Java installation
set JAVA_HOME=C:\Program Files\Eclipse Adoptium\jdk-17.0.16.8-hotspot

:: Add Java to PATH
set PATH=%JAVA_HOME%\bin;%PATH%

echo JAVA_HOME is set to %JAVA_HOME%
echo Running Gradle...

:: Run Gradle with the provided arguments
call gradlew.bat %*

exit /b %ERRORLEVEL%
