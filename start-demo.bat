@echo off
chcp 936 >nul
setlocal EnableExtensions EnableDelayedExpansion
title 量寻失物招领 - 一键启动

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
    echo [错误] 找不到启动辅助脚本: "%PS1%"
    pause
    exit /b 1
)
if not exist "%MYSQLD%" (
    echo [错误] 找不到 MySQL 程序: "%MYSQLD%"
    pause
    exit /b 1
)
if not exist "%ROOT%\.local\my-local.cnf" (
    echo [错误] 找不到项目 MySQL 配置文件: "%ROOT%\.local\my-local.cnf"
    pause
    exit /b 1
)
if not exist "%ROOT%\backend\src\main\resources\application-local.yml" (
    echo [错误] 找不到后端本地配置: backend\src\main\resources\application-local.yml
    pause
    exit /b 1
)
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [错误] 找不到 Java: "%JAVA_HOME%\bin\java.exe"
    pause
    exit /b 1
)
where npm >nul 2>nul
if errorlevel 1 (
    echo [错误] 找不到 npm，请确认 Node.js 已安装并加入 PATH
    pause
    exit /b 1
)

if not exist "%JAR%" (
    echo [信息] 未找到后端 jar，正在自动构建...
    pushd "%ROOT%\backend"
    call mvn -B -DskipTests clean package
    if errorlevel 1 (
        popd
        echo [错误] 后端构建失败，请检查 Maven/JDK 环境
        pause
        exit /b 1
    )
    popd
)
if not exist "%ROOT%\frontend\node_modules" (
    echo [信息] 未找到前端依赖，正在执行 npm install...
    pushd "%ROOT%\frontend"
    call npm install
    if errorlevel 1 (
        popd
        echo [错误] 前端依赖安装失败
        pause
        exit /b 1
    )
    popd
)

echo [1/5] 清理上次遗留的项目进程...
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

echo [2/5] 启动 MySQL（端口 %DB_PORT%）...
start "" /B "%MYSQLD%" --defaults-file="%ROOT%\.local\my-local.cnf" --port=%DB_PORT% > "%LOCAL%\mysql-demo.log" 2>&1
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" waitport %DB_PORT% 30
if errorlevel 1 goto mysqlfail

echo [3/5] 启动后端（端口 %BACKEND_PORT%，数据库端口 %DB_PORT%）...
cd /d "%ROOT%\backend"
set "SPRING_DATASOURCE_URL=jdbc:mysql://127.0.0.1:%DB_PORT%/campus_lost_found?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
start "" /B "%JAVA_HOME%\bin\java.exe" -jar target\campus-lost-found-backend-1.0.0.jar --spring.profiles.active=local --server.port=%BACKEND_PORT% > "%LOCAL%\backend-demo.log" 2>&1
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" waithealth %BACKEND_PORT% 60
if errorlevel 1 goto backendfail

echo [4/5] 启动前端（端口 %FRONTEND_PORT%）...
cd /d "%ROOT%\frontend"
set "VITE_API_TARGET=http://127.0.0.1:%BACKEND_PORT%"
set "VITE_PORT=%FRONTEND_PORT%"
start "" /B cmd /c "npm run dev -- --host 127.0.0.1 --port %FRONTEND_PORT%" > "%LOCAL%\frontend-demo.log" 2>&1
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" waitport %FRONTEND_PORT% 30
if errorlevel 1 goto frontendfail

echo [5/5] 正在打开浏览器...
start "" "http://127.0.0.1:%FRONTEND_PORT%"

echo.
echo ============================================================
echo   量寻失物招领 启动成功
echo   前端页面 : http://127.0.0.1:%FRONTEND_PORT%
echo   后端接口 : http://127.0.0.1:%BACKEND_PORT%/api/health
echo   MySQL    : 127.0.0.1:%DB_PORT%
echo   示例账号 : 1145141919810 / 123456
echo   管理员   : admin / Admin@123
echo ------------------------------------------------------------
echo   按任意键或关闭本窗口将停止全部服务并释放端口
echo ============================================================
pause >nul
goto cleanup

:portfail
echo [错误] 未能找到可用端口（MySQL 13307-13350 / 后端 8080-8099 / 前端 5173-5199）
goto cleanup

:mysqlfail
echo [错误] MySQL 启动失败，日志如下：
if exist "%LOCAL%\mysql-demo.log" type "%LOCAL%\mysql-demo.log"
goto cleanup

:backendfail
echo [错误] 后端启动失败，日志如下：
if exist "%LOCAL%\backend-demo.log" type "%LOCAL%\backend-demo.log"
goto cleanup

:frontendfail
echo [错误] 前端启动失败，日志如下：
if exist "%LOCAL%\frontend-demo.log" type "%LOCAL%\frontend-demo.log"
goto cleanup

:cleanup
echo.
echo 正在停止服务并释放端口...
powershell -NoProfile -ExecutionPolicy Bypass -File "%PS1%" cleanup >nul 2>&1
echo 已停止全部服务。
endlocal
exit /b 0
