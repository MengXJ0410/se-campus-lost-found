param(
    [switch]$NoPauseOnError
)

$ErrorActionPreference = "Stop"
$ScriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$Root = Split-Path -Parent $ScriptDir
$Local = Join-Path $Root ".local"
$Launcher = Join-Path $ScriptDir "launcher.ps1"
$Mysqld = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe"
$MysqlExe = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
$SqlRoot = $Root -replace "\\", "/"

if (-not $env:JAVA_HOME) { $env:JAVA_HOME = "C:\Java\jdk-17" }
$env:Path = "$($env:JAVA_HOME)\bin;$env:Path"
$Jar = Join-Path $Root "backend\target\campus-lost-found-backend-1.0.0.jar"

if (-not (Test-Path $Local)) { New-Item -ItemType Directory -Force -Path $Local | Out-Null }
try { $Host.UI.RawUI.WindowTitle = "量寻失物招领 - 一键启动" } catch {}

$script:DbPort = 0
$script:BackendPort = 0
$script:FrontendPort = 0
$script:Ran = $false

function Pause-Key {
    param([string]$Message = "按回车键关闭窗口...")
    if ($NoPauseOnError) { return }
    Read-Host $Message | Out-Null
}

function Stop-Services {
    $oldErrorAction = $ErrorActionPreference
    $ErrorActionPreference = "SilentlyContinue"
    $rules = @(
        @{ Name = '^mysqld\.exe$'; Cmd = 'my-local\.cnf' },
        @{ Name = '^javaw?\.exe$'; Cmd = 'campus-lost-found-backend' },
        @{ Name = '^node\.exe$'; Cmd = 'se-train-ticket[\\/].*vite' },
        @{ Name = '^(powershell|pwsh)\.exe$'; Cmd = '-File\s+.*se-train-ticket[\\/].*monitor\.ps1' },
        @{ Name = '^(powershell|pwsh)\.exe$'; Cmd = '-File\s+.*se-train-ticket[\\/].*demo-ui\.ps1' },
        @{ Name = '^(powershell|pwsh)\.exe$'; Cmd = '-File\s+.*launcher\.ps1\s+watchdog' }
    )
    $targets = @()
    $procs = Get-CimInstance Win32_Process -ErrorAction SilentlyContinue
    foreach ($p in $procs) {
        if (-not $p.CommandLine -or $p.ProcessId -eq $PID) { continue }
        foreach ($rule in $rules) {
            if ($p.Name -match $rule.Name -and $p.CommandLine -match $rule.Cmd) {
                $targets += $p.ProcessId
                break
            }
        }
    }
    foreach ($procId in ($targets | Sort-Object -Unique)) {
        & taskkill.exe /PID $procId /T /F *> $null
    }
    Start-Sleep -Milliseconds 600
    $script:Ran = $false
    $ErrorActionPreference = $oldErrorAction
}

function Find-FreePort {
    param([int]$Start, [int]$End)
    for ($port = $Start; $port -le $End; $port++) {
        $listener = $null
        try {
            $listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, $port)
            $listener.Start()
            $listener.Stop()
            return $port
        } catch {
            if ($listener) { try { $listener.Stop() } catch {} }
        }
    }
    return 0
}

function Test-LocalPort {
    param([int]$Port)
    $client = $null
    try {
        $client = [System.Net.Sockets.TcpClient]::new()
        $client.Connect("127.0.0.1", $Port)
        return $true
    } catch {
        return $false
    } finally {
        if ($client) { $client.Close() }
    }
}

function Wait-Port {
    param([int]$Port, [int]$TimeoutSeconds)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-LocalPort $Port) { return $true }
        Start-Sleep -Milliseconds 400
    }
    return $false
}

function Wait-Health {
    param([int]$Port, [int]$TimeoutSeconds)
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $r = Invoke-WebRequest -Uri "http://127.0.0.1:$Port/api/health" -UseBasicParsing -TimeoutSec 2
            if ($r.StatusCode -eq 200) { return $true }
        } catch {}
        Start-Sleep -Milliseconds 500
    }
    return $false
}

function Show-LogTail {
    param([string]$File)
    if (Test-Path $File) {
        $text = Get-Content -LiteralPath $File -Encoding UTF8 -Tail 25 -ErrorAction SilentlyContinue
        if ($text) { Write-Host ($text -join [Environment]::NewLine) -ForegroundColor DarkGray }
    }
}

function Check-BeforeStart {
    $errors = @()
    if (-not (Test-Path $Mysqld)) { $errors += "找不到 MySQL 程序: $Mysqld" }
    if (-not (Test-Path $MysqlExe)) { $errors += "找不到 MySQL 客户端: $MysqlExe" }
    if (-not (Test-Path (Join-Path $Local "my-local.cnf"))) { $errors += "找不到项目 MySQL 配置: $Local\my-local.cnf" }
    if (-not (Test-Path (Join-Path $Root "backend\src\main\resources\application-local.yml"))) { $errors += "找不到后端本地配置 application-local.yml" }
    if (-not (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) { $errors += "找不到 Java: $env:JAVA_HOME\bin\java.exe" }
    if (-not (Get-Command npm -ErrorAction SilentlyContinue)) { $errors += "找不到 npm，请确认 Node.js 已安装并加入 PATH" }
    if ($errors.Count -gt 0) {
        foreach ($e in $errors) { Write-Host "[错误] $e" -ForegroundColor Red }
        Pause-Key
        exit 1
    }
    if (-not (Test-Path $Jar)) {
        Write-Host "[信息] 未找到后端 jar，正在自动构建..." -ForegroundColor Yellow
        Push-Location (Join-Path $Root "backend")
        try {
            & mvn -B -DskipTests clean package
            if ($LASTEXITCODE -ne 0) {
                Write-Host "[错误] 后端构建失败，请检查 Maven/JDK 环境" -ForegroundColor Red
                Pause-Key
                exit 1
            }
        } finally { Pop-Location }
    }
    if (-not (Test-Path (Join-Path $Root "frontend\node_modules"))) {
        Write-Host "[信息] 未找到前端依赖，正在执行 npm install..." -ForegroundColor Yellow
        Push-Location (Join-Path $Root "frontend")
        try {
            & npm install
            if ($LASTEXITCODE -ne 0) {
                Write-Host "[错误] 前端依赖安装失败" -ForegroundColor Red
                Pause-Key
                exit 1
            }
        } finally { Pop-Location }
    }
}

function Start-AllServices {
    Write-Host "[1/5] 清理上次遗留的项目进程..." -ForegroundColor Cyan
    Stop-Services
    $script:DbPort = Find-FreePort 13307 13350
    $script:BackendPort = Find-FreePort 8080 8099
    $script:FrontendPort = Find-FreePort 5173 5199
    if ($script:DbPort -le 0 -or $script:BackendPort -le 0 -or $script:FrontendPort -le 0) {
        Write-Host "[错误] 未能找到可用端口（MySQL 13307-13350 / 后端 8080-8099 / 前端 5173-5199）" -ForegroundColor Red
        return $false
    }

    $serviceInput = Join-Path $Local "service-stdin.txt"
    Set-Content -Path $serviceInput -Value "" -Encoding ASCII

    Write-Host "[2/5] 启动 MySQL（端口 $($script:DbPort)）..." -ForegroundColor Cyan
    Start-Process -FilePath $Mysqld `
        -ArgumentList @("--defaults-file=$Local\my-local.cnf", "--port=$($script:DbPort)") `
        -WorkingDirectory $Root -WindowStyle Hidden `
        -RedirectStandardInput $serviceInput `
        -RedirectStandardOutput (Join-Path $Local "mysql-demo.log") `
        -RedirectStandardError (Join-Path $Local "mysql-demo-err.log") | Out-Null
    if (-not (Wait-Port $script:DbPort 30)) {
        Write-Host "[错误] MySQL 启动失败，日志如下：" -ForegroundColor Red
        Show-LogTail (Join-Path $Local "mysql-demo.log")
        Show-LogTail (Join-Path $Local "mysql-demo-err.log")
        return $false
    }

    Write-Host "[3/5] 启动后端（端口 $($script:BackendPort)，数据库端口 $($script:DbPort)）..." -ForegroundColor Cyan
    $env:SPRING_DATASOURCE_URL = "jdbc:mysql://127.0.0.1:$($script:DbPort)/campus_lost_found?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"
    $env:LOGGING_LEVEL_COM_CAMPUSLOSTFOUND_MAPPER = "DEBUG"
    $java = Join-Path $env:JAVA_HOME "bin\java.exe"
    Start-Process -FilePath $java `
        -ArgumentList @("-jar", "target\campus-lost-found-backend-1.0.0.jar", "--spring.profiles.active=local", "--server.port=$($script:BackendPort)") `
        -WorkingDirectory (Join-Path $Root "backend") -WindowStyle Hidden `
        -RedirectStandardInput $serviceInput `
        -RedirectStandardOutput (Join-Path $Local "backend-demo.log") `
        -RedirectStandardError (Join-Path $Local "backend-demo-err.log") | Out-Null
    if (-not (Wait-Health $script:BackendPort 60)) {
        Write-Host "[错误] 后端启动失败，日志如下：" -ForegroundColor Red
        Show-LogTail (Join-Path $Local "backend-demo.log")
        Show-LogTail (Join-Path $Local "backend-demo-err.log")
        return $false
    }

    Write-Host "[4/5] 启动前端（端口 $($script:FrontendPort)）..." -ForegroundColor Cyan
    $env:VITE_API_TARGET = "http://127.0.0.1:$($script:BackendPort)"
    $env:VITE_PORT = "$($script:FrontendPort)"
    $argLine = "npm run dev -- --host 127.0.0.1 --port $($script:FrontendPort)"
    Start-Process -FilePath "cmd.exe" -ArgumentList @("/c", $argLine) `
        -WorkingDirectory (Join-Path $Root "frontend") -WindowStyle Hidden `
        -RedirectStandardInput $serviceInput `
        -RedirectStandardOutput (Join-Path $Local "frontend-demo.log") `
        -RedirectStandardError (Join-Path $Local "frontend-demo-err.log") | Out-Null
    if (-not (Wait-Port $script:FrontendPort 30)) {
        Write-Host "[错误] 前端启动失败，日志如下：" -ForegroundColor Red
        Show-LogTail (Join-Path $Local "frontend-demo.log")
        Show-LogTail (Join-Path $Local "frontend-demo-err.log")
        return $false
    }

    Write-Host "[5/5] 打开后端数据流监控窗口并打开浏览器..." -ForegroundColor Cyan
    $monitor = Join-Path $ScriptDir "monitor.ps1"
    $monitorLog = Join-Path $Local "backend-demo.log"
    Start-Process -FilePath "powershell.exe" -ArgumentList @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", $monitor, "-LogPath", $monitorLog) -WindowStyle Normal | Out-Null
    Start-Process "http://127.0.0.1:$($script:FrontendPort)" | Out-Null
    if (-not $script:Ran) {
        $script:Ran = $true
        Start-Process -FilePath "powershell.exe" -WindowStyle Hidden -ArgumentList @("-NoProfile", "-ExecutionPolicy", "Bypass", "-File", $Launcher, "watchdog", "$PID") | Out-Null
    }
    return $true
}

function Show-Menu {
    $dbState = if (Test-LocalPort $script:DbPort) { "运行中" } else { "未运行" }
    $backendState = if (Test-LocalPort $script:BackendPort) { "运行中" } else { "未运行" }
    $frontendState = if (Test-LocalPort $script:FrontendPort) { "运行中" } else { "未运行" }
    Write-Host ""
    Write-Host "============================================================" -ForegroundColor Cyan
    Write-Host "  量寻失物招领 运行中" -ForegroundColor Green
    Write-Host "  前端页面 : http://127.0.0.1:$($script:FrontendPort)    [$frontendState]"
    Write-Host "  后端接口 : http://127.0.0.1:$($script:BackendPort)/api/health    [$backendState]"
    Write-Host "  MySQL    : 127.0.0.1:$($script:DbPort)    [$dbState]"
    Write-Host "  示例账号 : 1145141919810 / 123456"
    Write-Host "  管理员   : admin / Admin@123"
    Write-Host "  监控窗口 : 后端数据流监控（API 请求/响应 + SQL 日志）"
    Write-Host "------------------------------------------------------------"
    Write-Host "  [ 1 ] 退出系统"
    Write-Host "  [ 2 ] 重启系统"
    Write-Host "  [ 3 ] 重置演示数据"
    Write-Host "  [ 4 ] 打开日志"
    Write-Host "============================================================" -ForegroundColor Cyan
}

function Reset-DemoData {
    Write-Host ""
    Write-Host "警告：重置演示数据会清空当前业务数据并恢复初始种子库。" -ForegroundColor Yellow
    $confirm = Read-Host "确认重置请输入 Y 并按回车（直接回车取消）"
    if ($null -eq $confirm) {
        Write-Host ""
        Write-Host "控制台输入已结束，自动退出并停止全部服务..." -ForegroundColor Yellow
        Stop-Services
        exit 0
    }
    $confirm = $confirm.ToString().Trim()
    if ($confirm -ne "Y" -and $confirm -ne "y") {
        Write-Host "已取消重置。"
        return
    }
    Write-Host "正在重置演示数据..."
    $log = Join-Path $Local "reset-demo.log"
    & $MysqlExe --host=127.0.0.1 --port=$($script:DbPort) --user=root --default-character-set=utf8mb4 "--execute=source $SqlRoot/database/schema.sql" *> $log
    $code = $LASTEXITCODE
    if ($code -eq 0) {
        & $MysqlExe --host=127.0.0.1 --port=$($script:DbPort) --user=root --default-character-set=utf8mb4 "--execute=source $SqlRoot/database/seed.sql" *>> $log
        $code = $LASTEXITCODE
    }
    if ($code -ne 0) {
        Write-Host "[错误] 重置失败，日志如下：" -ForegroundColor Red
        Show-LogTail $log
        return
    }
    Write-Host "演示数据已重置：5 用户、7 分类、12 地点、2 条实拍图信息、0 认领、0 通知。" -ForegroundColor Green
}

Write-Host "正在检查运行环境..." -ForegroundColor DarkGray
Check-BeforeStart

if (-not (Start-AllServices)) {
    Stop-Services
    Pause-Key
    exit 1
}

while ($true) {
    Show-Menu
    try {
        $choice = Read-Host "请输入数字并按回车"
    } catch {
        Write-Host ""
        Write-Host "控制台输入已结束，自动退出并停止全部服务..." -ForegroundColor Yellow
        Stop-Services
        exit 0
    }
    if ($null -eq $choice) {
        Write-Host ""
        Write-Host "控制台输入已结束，自动退出并停止全部服务..." -ForegroundColor Yellow
        Stop-Services
        exit 0
    }
    $choice = $choice.ToString().Trim()
    switch ($choice) {
        "1" {
            Write-Host ""
            Write-Host "正在退出系统，停止全部服务并释放端口..." -ForegroundColor Cyan
            Stop-Services
            Write-Host "已退出系统。" -ForegroundColor Green
            exit 0
        }
        "2" {
            Write-Host ""
            Write-Host "正在重启系统..." -ForegroundColor Cyan
            Stop-Services
            if (Start-AllServices) {
                Write-Host "重启成功。" -ForegroundColor Green
            } else {
                Stop-Services
                Pause-Key
                exit 1
            }
        }
        "3" {
            Reset-DemoData
        }
        "4" {
            Start-Process "explorer.exe" -ArgumentList $Local | Out-Null
            Write-Host "已打开日志目录: $Local"
        }
        default {
            Write-Host ""
            Write-Host "输入无效，请输入 1-4 的数字后按回车。" -ForegroundColor Yellow
        }
    }
}
