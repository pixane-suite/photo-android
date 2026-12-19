@echo off
rem Outil de l'auteur : cree la cle qui signe Pixane Photo pour Android, UNE SEULE FOIS.
rem Le mot de passe est tape ici, jamais enregistre. La cle reste dans %USERPROFILE%\Pixane-cle, jamais dans le depot.
chcp 65001 >nul
set "CLE=%USERPROFILE%\Pixane-cle\pixane-android.p12"
if exist "%CLE%" (echo La cle existe deja : rien n'est change. & pause & exit /b 0)
if not exist "%USERPROFILE%\Pixane-cle" mkdir "%USERPROFILE%\Pixane-cle"
echo Choisissez un mot de passe (6 caracteres au moins). Il ne s'affiche pas pendant la frappe : c'est normal.
echo Notez-le bien : sans cette cle et ce mot de passe, plus aucune mise a jour ne sera possible.
echo.
"C:\Program Files\Zulu\zulu-21\bin\keytool.exe" -genkeypair -keystore "%CLE%" -storetype PKCS12 -alias pixane -keyalg RSA -keysize 4096 -validity 18250 -dname "CN=Georges Christophe (chrypox), O=Suite Pixane"
echo.
if exist "%CLE%" (echo Cle creee : %CLE% & echo Gardez-en une copie ailleurs, par exemple sur une cle USB.) else (echo La cle n'a pas ete creee : relancez ce fichier.)
pause
