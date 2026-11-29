@echo off
rem ---------------------------------------------------------------------------
rem  CertiVerify Maven Wrapper for Windows.
rem  Uses Apache Maven 3.9.9. Downloads it once into %USERPROFILE%\.m2\wrapper,
rem  so you do not need to install Maven yourself. Needs Java 21 on PATH.
rem  Example:   mvnw.cmd clean package
rem ---------------------------------------------------------------------------
setlocal
set "BASEDIR=%~dp0"
set "MAVEN_VERSION=3.9.9"
set "DIST_URL="
for /f "usebackq eol=# tokens=1,* delims==" %%A in ("%BASEDIR%.mvn\wrapper\maven-wrapper.properties") do (
  if "%%A"=="distributionUrl" set "DIST_URL=%%B"
)
if "%DIST_URL%"=="" (
  echo [mvnw] distributionUrl is missing in .mvn\wrapper\maven-wrapper.properties
  exit /b 1
)
set "WRAPPER_DIR=%USERPROFILE%\.m2\wrapper\dists\apache-maven-%MAVEN_VERSION%"
set "MVN_CMD=%WRAPPER_DIR%\apache-maven-%MAVEN_VERSION%\bin\mvn.cmd"

if exist "%MVN_CMD%" goto run
echo [mvnw] First run: downloading Apache Maven %MAVEN_VERSION% ...
powershell -NoProfile -ExecutionPolicy Bypass -Command ^
  "$ErrorActionPreference='Stop';" ^
  "[Net.ServicePointManager]::SecurityProtocol=[Net.SecurityProtocolType]::Tls12;" ^
  "New-Item -ItemType Directory -Force -Path $env:WRAPPER_DIR | Out-Null;" ^
  "$zip=Join-Path $env:WRAPPER_DIR 'maven.zip';" ^
  "Invoke-WebRequest -UseBasicParsing -Uri $env:DIST_URL -OutFile $zip;" ^
  "Expand-Archive -Force -Path $zip -DestinationPath $env:WRAPPER_DIR;" ^
  "Remove-Item $zip"
if errorlevel 1 (
  echo [mvnw] Could not download Maven. Check your internet connection and try again.
  exit /b 1
)
if not exist "%MVN_CMD%" (
  echo [mvnw] Maven download finished but mvn.cmd was not found in %WRAPPER_DIR%
  exit /b 1
)

:run
call "%MVN_CMD%" -f "%BASEDIR%pom.xml" %*
exit /b %ERRORLEVEL%
