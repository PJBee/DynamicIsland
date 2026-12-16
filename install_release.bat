@echo off
chcp 65001 >nul
title Dynamic Island - Install release
cd /d "%~dp0"
set "ADB=C:\Android\Sdk\platform-tools\adb.exe"
set "PKG=com.mohamed.dynamicisland"
set "LOG=%~dp0install_log.txt"

set "APK="
for %%f in (release\DynamicIsland-*.apk) do set "APK=%%f"
if not defined APK (
  echo No APK found in the release folder. Run make_release.bat first.
  goto end
)

> "%LOG%" echo ==== APK: %APK%
for %%A in ("%APK%") do >> "%LOG%" echo Size: %%~zA bytes

echo ==== Checking the APK signature
set "APKSIGNER="
for /d %%d in ("C:\Android\Sdk\build-tools\*") do if exist "%%d\apksigner.bat" set "APKSIGNER=%%d\apksigner.bat"
if defined APKSIGNER (
  call "%APKSIGNER%" verify --print-certs "%APK%" >> "%LOG%" 2>&1
  if errorlevel 1 (>> "%LOG%" echo !!! SIGNATURE CHECK FAILED) else (>> "%LOG%" echo Signature OK)
) else (
  >> "%LOG%" echo apksigner not found - skipping signature check
)

echo ==== Phone
"%ADB%" devices -l >> "%LOG%" 2>&1
"%ADB%" shell getprop ro.build.version.release >> "%LOG%" 2>&1
"%ADB%" shell getprop ro.product.manufacturer >> "%LOG%" 2>&1

echo ==== Leftovers of the old app (all users / kept data)
>> "%LOG%" echo ---- packages before:
"%ADB%" shell pm list packages -u ^| grep dynamicisland >> "%LOG%" 2>&1
"%ADB%" shell pm list users >> "%LOG%" 2>&1

rem تحديث فوق النسخة الموجودة (بيحافظ على الأذونات وإعدادات شاومي).
rem لو فشل بسبب مفتاح مختلف، شغّله بـ: install_release.bat clean
if /i "%~1"=="clean" (
  echo ==== Removing the old app completely
  "%ADB%" uninstall %PKG% >> "%LOG%" 2>&1
  "%ADB%" shell pm uninstall %PKG% >> "%LOG%" 2>&1
)

echo ==== Installing the release APK
>> "%LOG%" echo ---- install:
"%ADB%" install -r "%APK%" >> "%LOG%" 2>&1
if errorlevel 1 (
  >> "%LOG%" echo ==== INSTALL FAILED
) else (
  >> "%LOG%" echo ==== INSTALL OK
  "%ADB%" shell am start -n %PKG%/.MainActivity >nul 2>&1
)

echo.
type "%LOG%"

:end
echo.
echo (send install_log.txt or this screen to Claude if it failed)
pause
