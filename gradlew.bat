@echo off
where gradle >nul 2>nul
if %ERRORLEVEL% EQU 0 (gradle %* & exit /b %ERRORLEVEL%)
echo Install Gradle 8.7 or open this project in Android Studio.
exit /b 1
