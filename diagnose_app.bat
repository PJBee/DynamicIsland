@echo off
chcp 65001 >nul
title Dynamic Island - Why does the app stop?
cd /d "%~dp0"
set "ADB=C:\Android\Sdk\platform-tools\adb.exe"
set "PKG=com.mohamed.dynamicisland"

"%ADB%" logcat -c
echo ============================================================
echo  NOW: on the phone, open the app, close it, open it again -
echo  do whatever makes it stop working. Then press any key here.
echo ============================================================
pause >nul

echo Collecting logs...
"%ADB%" logcat -d -v time > "%~dp0app_logcat_full.txt" 2>&1
"%ADB%" logcat -d -b crash -v time > "%~dp0app_crash.txt" 2>&1
"%ADB%" shell dumpsys package %PKG% > "%~dp0app_package.txt" 2>&1
"%ADB%" shell settings get secure enabled_accessibility_services > "%~dp0app_a11y.txt" 2>&1
"%ADB%" shell settings get secure enabled_notification_listeners >> "%~dp0app_a11y.txt" 2>&1
"%ADB%" shell dumpsys activity services %PKG% > "%~dp0app_services.txt" 2>&1

echo.
echo ==== Crashes:
type "%~dp0app_crash.txt"
echo.
echo Done. Tell Claude "done" - it can read the log files from this folder.
pause
