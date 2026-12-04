@echo off
REM Runs the Dark Pattern Detector. First run builds the project (needs internet once).
cd /d "%~dp0"
if not exist target\dark-pattern-detector.jar (
  echo Building the project for the first time. This downloads Selenium and takes 1-2 minutes...
  call mvn -q clean package -DskipTests
  if errorlevel 1 (
    echo.
    echo Build failed. Check that Java 17+ and Maven are installed ^(see README, Troubleshooting^).
    pause
    exit /b 1
  )
)
java -jar target\dark-pattern-detector.jar %*
pause
