@echo off
rem Ouvre la tablette simulee (fenetre visible), sans rien envoyer a Google
set "ANDROID_SDK_ROOT=D:\dev-pixane\android\sdk"
set "ANDROID_AVD_HOME=D:\dev-pixane\android\avd"
set "ANDROID_USER_HOME=D:\dev-pixane\android\utilisateur"
start "" "D:\dev-pixane\android\sdk\emulator\emulator.exe" -avd tablette-pixane -no-metrics -no-boot-anim -no-snapshot
