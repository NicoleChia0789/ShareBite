@echo off
setlocal
cd /d "%~dp0"
if defined JAVA_HOME set "PATH=%JAVA_HOME%\bin;%PATH%"
call gradlew.bat :app:assembleDemoDebug --no-configuration-cache
if errorlevel 1 exit /b 1
echo APK: app\build\outputs\apk\demo\debug\app-demo-debug.apk
