@echo off
rem Compile la version publique (sans Internet, sans captures ni banc d'essai), a signer ensuite avec signer-android.cmd
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Zulu\zulu-21"
set "GRADLE_USER_HOME=D:\dev-pixane\android\gradle-cache"
set "ANDROID_USER_HOME=D:\dev-pixane\android\utilisateur"
call D:\dev-pixane\android\gradle-9.9.4\bin\gradle.bat --console=plain -q :app:assembleRelease %*
if errorlevel 1 (echo ECHEC & exit /b 1)
echo Compilation OK
