@echo off
cd /d "%~dp0"
if exist "C:\Program Files\Java\jdk-24\bin\javaw.exe" (
  start "" "C:\Program Files\Java\jdk-24\bin\javaw.exe" -jar CP-Compass.jar
) else (
  java -jar CP-Compass.jar
  if errorlevel 1 pause
)
