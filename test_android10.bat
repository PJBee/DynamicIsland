@echo off
chcp 65001 >nul
cd /d "%~dp0"
set SDK=C:\Android\Sdk
set IMG=system-images;android-29;google_apis;x86_64
set AVD=Android10

set SDKM=
for /d %%D in ("%SDK%\cmdline-tools\*") do if exist "%%D\bin\sdkmanager.bat" set SDKM=%%D\bin
if "%SDKM%"=="" (
  echo [!] مش لاقي sdkmanager جوه %SDK%\cmdline-tools
  pause
  exit /b 1
)

echo === 1) تنزيل المحاكي وصورة أندرويد 10 (حوالي 1.5 جيجا، مرة واحدة بس) ===
echo y | call "%SDKM%\sdkmanager.bat" --sdk_root="%SDK%" "emulator" "platform-tools" "%IMG%"

echo === 2) إنشاء جهاز وهمي باسم %AVD% ===
if not exist "%USERPROFILE%\.android\avd\%AVD%.avd" (
  echo no | call "%SDKM%\avdmanager.bat" create avd -n %AVD% -k "%IMG%" -d pixel_4
)

echo === 3) تشغيل المحاكي ===
start "" "%SDK%\emulator\emulator.exe" -avd %AVD% -no-snapshot-save
"%SDK%\platform-tools\adb.exe" -e wait-for-device
:boot
"%SDK%\platform-tools\adb.exe" -e shell getprop sys.boot_completed 2>nul | findstr 1 >nul
if errorlevel 1 (
  timeout /t 3 >nul
  goto boot
)

echo === 4) تثبيت أحدث نسخة من فولدر release ===
set APK=
for /f "delims=" %%F in ('dir /b /o-d "release\DynamicIsland-*.apk" 2^>nul') do if not defined APK set APK=release\%%F
if "%APK%"=="" (
  echo [!] مفيش APK في release - شغّل make_release.bat الأول
  pause
  exit /b 1
)
echo تثبيت %APK%
"%SDK%\platform-tools\adb.exe" -e install -r "%APK%"
"%SDK%\platform-tools\adb.exe" -e shell am start -n com.mohamed.dynamicisland/.MainActivity
echo.
echo [OK] التطبيق اتفتح على محاكي أندرويد 10.
echo نصيحة: عشان تشوف فتحة كاميرا في المحاكي: Settings ^> System ^> Developer options ^> Display cutout ^> Punch hole
pause
