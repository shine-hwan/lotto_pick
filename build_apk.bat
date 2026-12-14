@echo off
rem LottoPicker APK build: creates release\LottoPicker.apk
cd /d "%~dp0"
del build_result.txt 2> nul

if not defined JAVA_HOME (
  if exist "C:\Program Files\Android\Android Studio\jbr\bin\java.exe" set "JAVA_HOME=C:\Program Files\Android\Android Studio\jbr"
)
if not exist local.properties (
  if exist "%LOCALAPPDATA%\Android\Sdk" (
    > local.properties echo sdk.dir=%LOCALAPPDATA:\=\\%\\Android\\Sdk
  )
)

echo JAVA_HOME=%JAVA_HOME% > build_log.txt
type local.properties >> build_log.txt 2> nul
call gradlew.bat assembleDebug --no-daemon >> build_log.txt 2>&1
if errorlevel 1 (
  echo FAILED > build_result.txt
  echo Build FAILED. See build_log.txt
  exit /b 1
)

if not exist release mkdir release
copy /y app\build\outputs\apk\debug\app-debug.apk release\LottoPicker.apk > nul
echo OK > build_result.txt
echo Build OK: release\LottoPicker.apk
