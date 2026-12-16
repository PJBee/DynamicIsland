@echo off
chcp 65001 >nul
title Dynamic Island - Build and Install
cd /d "%~dp0"
set "LOG=%~dp0build_log.txt"
echo ==== START %date% %time% > "%LOG%"
set "SDK=C:\Android\Sdk"
> local.properties echo sdk.dir=C:/Android/Sdk
set "ADB=%SDK%\platform-tools\adb.exe"

echo ==== BUILD
powershell -NoProfile -Command "& { .\gradlew.bat assembleDebug --console=plain 2>&1 | ForEach-Object { $_; Add-Content -Path '%LOG%' -Value $_ -Encoding UTF8 }; exit $LASTEXITCODE }"
if errorlevel 1 (
  echo ==== BUILD FAILED  - send build_log.txt to Claude
  >> "%LOG%" echo ==== BUILD FAILED
  goto :end
)
echo ==== BUILD OK
>> "%LOG%" echo ==== BUILD OK

echo.
echo ==== PHONE
"%ADB%" devices -l
"%ADB%" install -r "app\build\outputs\apk\debug\app-debug.apk"
if errorlevel 1 (
  echo ==== INSTALL FAILED - check USB debugging
  goto :end
)
"%ADB%" shell am start -n com.mohamed.dynamicisland/.MainActivity >nul 2>&1
echo ==== INSTALL OK - app opened on the phone

:end
echo.
pause
