@echo off
chcp 65001 >nul
title Dynamic Island - Release build
cd /d "%~dp0"
> local.properties echo sdk.dir=C:/Android/Sdk

if exist keystore.properties goto build

echo ============================================================
echo  First time only: creating your release signing key
echo  KEEP release.jks AND YOUR PASSWORD SAFE.
echo  If you lose them you can never publish updates to the same app.
echo ============================================================
echo.
set "KEYTOOL="
for /f "delims=" %%k in ('powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0tools\find_keytool.ps1"') do set "KEYTOOL=%%k"
if not defined KEYTOOL goto keyfail
echo Using keytool: %KEYTOOL%
echo.
set /p KSNAME=Your name (English, for the certificate): 
set /p KSPASS=Choose a password (6+ characters, no spaces): 
echo.
"%KEYTOOL%" -genkeypair -v -keystore release.jks -alias dynamicisland -keyalg RSA -keysize 4096 -validity 10000 -storepass "%KSPASS%" -keypass "%KSPASS%" -dname "CN=%KSNAME%, O=%KSNAME%, C=EG"
if errorlevel 1 goto keyfail
> keystore.properties echo storeFile=release.jks
>> keystore.properties echo storePassword=%KSPASS%
>> keystore.properties echo keyAlias=dynamicisland
>> keystore.properties echo keyPassword=%KSPASS%
echo.
echo Key created: release.jks  (backup this file + your password somewhere safe!)
echo.

:build
echo ==== Stopping old Gradle processes (they can lock files)
call gradlew.bat --stop >nul 2>&1
timeout /t 2 /nobreak >nul
if exist "app\build\intermediates\dex\release" rmdir /s /q "app\build\intermediates\dex\release"
if exist "app\build\outputs\apk\release" rmdir /s /q "app\build\outputs\apk\release"

echo ==== BUILDING RELEASE APK
call gradlew.bat assembleRelease --console=plain --no-daemon
if errorlevel 1 goto buildfail

if not exist release mkdir release
for /f "tokens=2 delims==" %%v in ('findstr /c:"versionName" app\build.gradle.kts') do set VLINE=%%v
set VER=%VLINE: =%
set VER=%VER:"=%
copy /y "app\build\outputs\apk\release\app-release.apk" "release\DynamicIsland-%VER%.apk" >nul
echo.
echo ==== DONE
echo Your store-ready APK:  release\DynamicIsland-%VER%.apk
for %%A in ("release\DynamicIsland-%VER%.apk") do echo Size: %%~zA bytes
explorer release
goto end

:keyfail
echo ==== Could not find or run keytool.
echo      Install a JDK 17 or open the project once in Android Studio, then run this again.
goto end

:buildfail
echo ==== RELEASE BUILD FAILED - send the error to Claude

:end
echo.
pause
