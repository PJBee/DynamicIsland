@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo ===============================================
echo   فحص التوافق مع أندرويد 10 (NewApi lint)
echo ===============================================
call gradlew.bat --no-daemon :app:lintDebug
echo.
if not exist "app\build\reports\lint-compat.txt" (
  echo [!] التقرير مطلعش - شوف الأخطاء اللي فوق
  pause
  exit /b 1
)
findstr /C:"[NewApi]" "app\build\reports\lint-compat.txt" >nul
if errorlevel 1 (
  echo [OK] مفيش أي مشكلة توافق - التطبيق آمن على أندرويد 10
) else (
  echo [!] فيه أماكن محتاجة حماية - انسخ اللي تحت وابعته:
  echo.
  findstr /N /C:"[NewApi]" "app\build\reports\lint-compat.txt"
)
echo.
pause
