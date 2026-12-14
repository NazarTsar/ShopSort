@echo off
chcp 65001 >nul
rem Відкриває Android-частину проєкту (папка mobile) в Android Studio.
if exist "D:\studio\bin\studio64.exe" (
  start "" "D:\studio\bin\studio64.exe" "%~dp0mobile"
) else (
  echo Android Studio не знайдено в D:\studio. Відкрийте папку "mobile" вручну: File - Open.
  pause
)
