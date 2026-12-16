@echo off
chcp 65001 >nul
title Dynamic Island - Why does manual install fail?
cd /d "%~dp0"
set "ADB=C:\Android\Sdk\platform-tools\adb.exe"
set "LOG=%~dp0manual_install_log.txt"

echo Clearing the phone log...
"%ADB%" logcat -c
echo.
echo ============================================================
echo  NOW: on the phone, open DynamicIsland-1.0.0.apk from the
echo  file manager and try to install it until you see the error.
echo  Then come back here and press any key.
echo ============================================================
pause >nul

echo Collecting logs...
"%ADB%" logcat -d -v time > "%~dp0logcat_full.txt" 2>&1
"%ADB%" shell dumpsys package com.mohamed.dynamicisland > "%~dp0package_info.txt" 2>&1

> "%LOG%" echo ==== Phone
"%ADB%" shell getprop ro.product.manufacturer >> "%LOG%" 2>&1
"%ADB%" shell getprop ro.build.version.release >> "%LOG%" 2>&1
"%ADB%" shell getprop ro.mi.os.version.name >> "%LOG%" 2>&1
>> "%LOG%" echo ==== Installed package
findstr /i /c:"versionCode" /c:"versionName" /c:"installerPackageName" /c:"User " "%~dp0package_info.txt" >> "%LOG%"
>> "%LOG%" echo ==== Install errors
findstr /i /c:"INSTALL_FAILED" /c:"INSTALL_PARSE" /c:"PackageInstaller" /c:"dynamicisland" /c:"signature" /c:"SecurityCenter" /c:"miui.packageinstaller" "%~dp0logcat_full.txt" >> "%LOG%"

type "%LOG%"
echo.
echo Done. Claude can read the log files from this folder.
pause
