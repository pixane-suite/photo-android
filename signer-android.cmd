@echo off
rem Outil de l'auteur : signe la version publique, deja compilee (compiler-version.cmd), et verifie la signature.
rem Le mot de passe est tape ici, jamais enregistre.
chcp 65001 >nul
cd /d "%~dp0"
set "JAVA_HOME=C:\Program Files\Zulu\zulu-21"
set "CLE=%USERPROFILE%\Pixane-cle\pixane-android.p12"
set "SIGNER=D:\dev-pixane\android\sdk\build-tools\36.1.0\apksigner.bat"
set "ENTREE=app\build\outputs\apk\release\app-release-unsigned.apk"
if not exist "%CLE%" (echo Lancez d'abord creer-cle-android.cmd & pause & exit /b 1)
if not exist "%ENTREE%" (echo La version publique n'est pas compilee : compiler-version.cmd & pause & exit /b 1)
for /f "tokens=2 delims==" %%v in ('findstr /c:"versionName = " app\build.gradle.kts') do set "V=%%~v"
set "V=%V: =%"
set "V=%V:"=%"
if not exist publication mkdir publication
set "SORTIE=publication\Pixane-Photo-Android-%V%.apk"
echo Version %V%. Mot de passe de la cle (il ne s'affiche pas) :
call "%SIGNER%" sign --ks "%CLE%" --ks-key-alias pixane --v4-signing-enabled false --out "%SORTIE%" "%ENTREE%"
if errorlevel 1 (echo ECHEC de la signature & pause & exit /b 1)
call "%SIGNER%" verify --print-certs "%SORTIE%"
if errorlevel 1 (echo ECHEC de la verification & pause & exit /b 1)
echo.
echo Signe et verifie : %SORTIE%
pause
