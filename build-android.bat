@echo off
chcp 65001 >nul
title MusicFlow KMP - Android APK Builder
color 0B

echo ══════════════════════════════════════════════
echo   MusicFlow KMP - Android APK Builder
echo ══════════════════════════════════════════════
echo.

set "PROJECT_DIR=%~dp0"
set "SDK_DIR=%PROJECT_DIR%.android-sdk"
set "CMDTOOLS_DIR=%SDK_DIR%\cmdline-tools\latest"

:: Check Java
echo [1/5] Checking Java...
java -version 2>nul || (echo ERROR: Java not found! Install JDK 17 from https://adoptium.net & pause & exit /b 1)
echo OK
echo.

:: Setup SDK
echo [2/5] Setting up Android SDK...
set "ANDROID_HOME=%SDK_DIR%"
set "ANDROID_SDK_ROOT=%SDK_DIR%"
set "PATH=%CMDTOOLS_DIR%\bin;%SDK_DIR%\platform-tools;%PATH%"

if not exist "%CMDTOOLS_DIR%\bin\sdkmanager.bat" (
    echo Downloading Android CLI tools...
    if not exist "%SDK_DIR%\cmdline-tools" mkdir "%SDK_DIR%\cmdline-tools"
    powershell -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip' -OutFile '%TEMP%\cmdtools.zip'"
    powershell -Command "Expand-Archive -Path '%TEMP%\cmdtools.zip' -DestinationPath '%SDK_DIR%\cmdline-tools' -Force"
    if exist "%SDK_DIR%\cmdline-tools\cmdline-tools" rename "%SDK_DIR%\cmdline-tools\cmdline-tools" "latest"
    del "%TEMP%\cmdtools.zip" 2>nul
)
echo OK
echo.

:: Install packages
echo [3/5] Installing SDK packages...
echo y | "%CMDTOOLS_DIR%\bin\sdkmanager.bat" --licenses >nul 2>&1
"%CMDTOOLS_DIR%\bin\sdkmanager.bat" "platform-tools" "platforms;android-34" "build-tools;34.0.0" --sdk_root="%SDK_DIR%"
echo.

:: Configure
echo [4/5] Configuring...
echo sdk.dir=%SDK_DIR:\=/% > "%PROJECT_DIR%local.properties"

if not exist "%PROJECT_DIR%gradle\wrapper\gradle-wrapper.jar" (
    echo Downloading Gradle wrapper...
    powershell -Command "[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12; Invoke-WebRequest -Uri 'https://raw.githubusercontent.com/nicklausw/gradle-wrapper-jar/main/gradle-wrapper.jar' -OutFile '%PROJECT_DIR%gradle\wrapper\gradle-wrapper.jar'"
)
echo OK
echo.

:: BUILD
echo ══════════════════════════════════════════════
echo   Building Android APK (5-10 min first time)
echo ══════════════════════════════════════════════
echo.

cd /d "%PROJECT_DIR%"
call gradlew.bat :androidApp:assembleDebug --no-daemon

set "APK=%PROJECT_DIR%androidApp\build\outputs\apk\debug\androidApp-debug.apk"
if exist "%APK%" (
    echo.
    echo ══════════════════════════════════════════════
    echo   BUILD SUCCESSFUL!
    echo ══════════════════════════════════════════════
    echo   APK: %APK%
    if exist "%USERPROFILE%\Desktop" (
        copy "%APK%" "%USERPROFILE%\Desktop\MusicFlow.apk" >nul
        echo   Copied to Desktop: MusicFlow.apk
    )
    explorer "androidApp\build\outputs\apk\debug"
) else (
    echo BUILD FAILED - check errors above
)
echo.
pause
