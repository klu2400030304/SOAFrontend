@echo off
rem Checks that the tools needed by CertiVerify are installed.
echo === CertiVerify setup check ===
echo.
echo [Java - version 21 required]
java -version 2>&1 | findstr /i "version" || echo    NOT FOUND - install JDK 21
echo.
echo [Node.js and npm]
node -v || echo    NOT FOUND - install Node.js 18 or newer
call npm -v || echo    NOT FOUND
echo.
echo [PostgreSQL on port 5432]
powershell -NoProfile -Command "if (Get-NetTCPConnection -LocalPort 5432 -State Listen -ErrorAction SilentlyContinue) { '   PostgreSQL is running' } else { '   NOT RUNNING - start PostgreSQL' }"
echo.
echo [Ports that must be free: 8761 8080 8081 8082 8083 8084 5173]
powershell -NoProfile -Command "$used = 8761,8080,8081,8082,8083,8084,5173 | Where-Object { Get-NetTCPConnection -LocalPort $_ -State Listen -ErrorAction SilentlyContinue }; if ($used) { '   IN USE: ' + ($used -join ', ') + '  (run scripts\stop-all.bat)' } else { '   all free' }"
echo.
echo Maven is NOT required - backend\mvnw.cmd downloads it automatically.
echo Databases: run database\create-databases.sql once in pgAdmin.
echo.
pause
