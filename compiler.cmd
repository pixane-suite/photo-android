@echo off
rem Compile la version d'essai : app\build\outputs\apk\debug\app-debug.apk
set "JAVA_HOME=C:\Program Files\Zulu\zulu-21"
set "GRADLE_USER_HOME=D:\dev-pixane\android\gradle-cache"
set "ANDROID_USER_HOME=D:\dev-pixane\android\utilisateur"
cd /d "%~dp0"
call D:\dev-pixane\android\gradle-9.9.4\bin\gradle.bat --console=plain -q :app:assembleDebug %*
if errorlevel 1 (echo ECHEC & exit /b 1)
echo Compilation OK
