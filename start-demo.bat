@echo off
setlocal EnableExtensions EnableDelayedExpansion
title Liangxun Lost and Found - Launcher

cd /d "%~dp0"
set "ROOT=%~dp0"
if "%ROOT:~-1%"=="\" set "ROOT=%ROOT:~0,-1%"
set "LOCAL=%ROOT%\.local"
if not exist "%LOCAL%" mkdir "%LOCAL%"

set "PS1=%ROOT%\scripts\launcher.ps1"
set "MYSQLD=C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe"
if not defined JAVA_HOME set "JAVA_HOME=C:\Java\jdk-17"
set "PATH=%JAVA_HOME%\bin;%PATH%"
set "JAR=%ROOT%\backend\target\campus-lost-found-backend-1.0.0.jar"

if not exist "%PS1%" (
    echo [ERROR] launcher helper not found: "%PS1%"
    pause
    exit /b 1
)
if not exist "%MYSQLD%" (
    echo [ERROR] mysqld.exe not found: "%MYSQLD%"
    pause
    exit /b 1
)
if not exist "%ROOT%\.local\my-local.cnf" (
    echo [ERROR] MySQL local config not found: "%ROOT%\.local\my-local.cnf"
    pause
    exit /b 1
)
if not exist "%ROOT%\backend\src\main\resources\application-local.yml" (
    echo [ERROR] backend local config not found: backend\src\main\resources\application-local.yml
    pause
    exit /b 1
)
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [ERROR] java.exe not found: "%JAVA_HOME%\bin\java.exe"
    pause
    exit /b 1
)
where npm >nul 2>nul
if errorlevel 1 (
    echo [ERROR] npm not found. Please install Node.js and add it to PATH.
    pause
    exit /b 1
)

if not exist "%JAR%" (
    echo [INFO] Backend jar not found. Building with Maven...
    pushd "%ROOT%\backend"
    call mvn -B -DskipTests clean package
    if errorlevel 1 (
        popd
        echo [ERROR] Maven build failed.
        pause
        exit /b 1
    )
    popd
)
if not exist "%ROOT%\frontend\node_modules" (
    echo [INFO] Frontend dependencies not found. Running npm install...
    pushd "%ROOT%\frontend"
    call npm install
    if errorlevel 1 (
        popd
        echo [ERROR] npm install failed.
        pause
        exit /b 1
    )
    popd
)

echo [1/5] Cleaning leftover project processes...
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" cleanup >nul 2>&1

powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" freeport 13307 13350 > "%LOCAL%\demo-port-db.txt" 2>nul
set /p DB_PORT=<"%LOCAL%\demo-port-db.txt"
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" freeport 8080 8099 > "%LOCAL%\demo-port-backend.txt" 2>nul
set /p BACKEND_PORT=<"%LOCAL%\demo-port-backend.txt"
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" freeport 5173 5199 > "%LOCAL%\demo-port-frontend.txt" 2>nul
set /p FRONTEND_PORT=<"%LOCAL%\demo-port-frontend.txt"
if not defined DB_PORT goto portfail
if not defined BACKEND_PORT goto portfail
if not defined FRONTEND_PORT goto portfail

echo [2/5] Starting MySQL on port %DB_PORT%...
start "" /B "%MYSQLD%" --defaults-file="%ROOT%\.local\my-local.cnf" --port=%DB_PORT% > "%LOCAL%\mysql-demo.log" 2>&1
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" waitport %DB_PORT% 30
if errorlevel 1 goto mysqlfail

echo [3/5] Starting backend on port %BACKEND_PORT% (DB port %DB_PORT%)...
cd /d "%ROOT%\backend"
set "SPRING_DATASOURCE_URL=jdbc:mysql://127.0.0.1:%DB_PORT%/campus_lost_found?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
start "" /B "%JAVA_HOME%\bin\java.exe" -jar target\campus-lost-found-backend-1.0.0.jar --spring.profiles.active=local --server.port=%BACKEND_PORT% > "%LOCAL%\backend-demo.log" 2>&1
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" waithealth %BACKEND_PORT% 60
if errorlevel 1 goto backendfail

echo [4/5] Starting frontend on port %FRONTEND_PORT%...
cd /d "%ROOT%\frontend"
set "VITE_API_TARGET=http://127.0.0.1:%BACKEND_PORT%"
set "VITE_PORT=%FRONTEND_PORT%"
start "" /B cmd /c "npm run dev -- --host 127.0.0.1 --port %FRONTEND_PORT%" > "%LOCAL%\frontend-demo.log" 2>&1
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" waitport %FRONTEND_PORT% 30
if errorlevel 1 goto frontendfail

echo [5/5] Opening browser...
start "" "http://127.0.0.1:%FRONTEND_PORT%"

echo.
echo ============================================================
echo   Liangxun Lost and Found - READY
echo   Frontend : http://127.0.0.1:%FRONTEND_PORT%
echo   Backend  : http://127.0.0.1:%BACKEND_PORT%/api/health
echo   MySQL    : 127.0.0.1:%DB_PORT%
echo   Demo user: 1145141919810 / 123456
echo   Admin    : admin / Admin@123
echo ------------------------------------------------------------
echo   Press any key or close this window to stop all services.
echo ============================================================
pause >nul
goto cleanup

:portfail
echo [ERROR] No free port found (MySQL 13307-13350 / backend 8080-8099 / frontend 5173-5199).
goto cleanup

:mysqlfail
echo [ERROR] MySQL failed to start. Log:
if exist "%LOCAL%\mysql-demo.log" type "%LOCAL%\mysql-demo.log"
goto cleanup

:backendfail
echo [ERROR] Backend failed to start. Log:
if exist "%LOCAL%\backend-demo.log" type "%LOCAL%\backend-demo.log"
goto cleanup

:frontendfail
echo [ERROR] Frontend failed to start. Log:
if exist "%LOCAL%\frontend-demo.log" type "%LOCAL%\frontend-demo.log"
goto cleanup

:cleanup
echo.
echo Stopping services and releasing ports...
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" cleanup >nul 2>&1
echo All services stopped.
endlocal
exit /b 0
