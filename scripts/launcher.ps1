param(
    [Parameter(Position = 0)]
    [string]$Action = "cleanup",
    [Parameter(Position = 1)]
    [int]$Arg1 = 0,
    [Parameter(Position = 2)]
    [int]$Arg2 = 0
)

$ErrorActionPreference = "SilentlyContinue"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$root = Split-Path -Parent $scriptDir

function Stop-OldServices {
    $patterns = @(
        @{ Name = '^mysqld\.exe$'; Cmd = 'my-local\.cnf' },
        @{ Name = '^javaw?\.exe$'; Cmd = 'campus-lost-found-backend' },
        @{ Name = '^node\.exe$'; Cmd = 'se-train-ticket[\\/].*vite' }
    )
    $targets = @()
    $procs = Get-CimInstance Win32_Process -ErrorAction SilentlyContinue
    foreach ($p in $procs) {
        if (-not $p.CommandLine -or $p.ProcessId -eq $PID) { continue }
        foreach ($rule in $patterns) {
            if ($p.Name -match $rule.Name -and $p.CommandLine -match $rule.Cmd) {
                $targets += $p.ProcessId
                break
            }
        }
    }
    foreach ($procId in ($targets | Sort-Object -Unique)) {
        & taskkill.exe /PID $procId /T /F *> $null
    }
    Start-Sleep -Milliseconds 500
    Get-ChildItem (Join-Path $root ".local") -Filter "demo-*.pid" -ErrorAction SilentlyContinue | Remove-Item -Force
}

function Find-FreePort([int]$Start, [int]$End) {
    for ($port = $Start; $port -le $End; $port++) {
        $listener = $null
        try {
            $listener = [System.Net.Sockets.TcpListener]::new([System.Net.IPAddress]::Loopback, $port)
            $listener.Start()
            $listener.Stop()
            Write-Output $port
            exit 0
        } catch {
            if ($listener) {
                try { $listener.Stop() } catch {}
            }
        }
    }
    exit 1
}

function Wait-Port([int]$Port, [int]$TimeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $client = $null
        try {
            $client = [System.Net.Sockets.TcpClient]::new()
            $client.Connect('127.0.0.1', $Port)
            $client.Close()
            exit 0
        } catch {
            if ($client) { $client.Close() }
        }
        Start-Sleep -Milliseconds 400
    }
    exit 1
}

function Wait-Health([int]$Port, [int]$TimeoutSeconds) {
    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $r = Invoke-WebRequest -Uri "http://127.0.0.1:$Port/api/health" -UseBasicParsing -TimeoutSec 2
            if ($r.StatusCode -eq 200) { exit 0 }
        } catch {}
        Start-Sleep -Milliseconds 500
    }
    exit 1
}

switch ($Action.ToLower()) {
    "cleanup" {
        Stop-OldServices
        exit 0
    }
    "freeport" {
        Find-FreePort $Arg1 $Arg2
    }
    "waitport" {
        Wait-Port $Arg1 $Arg2
    }
    "waithealth" {
        Wait-Health $Arg1 $Arg2
    }
    default {
        Write-Output "Unknown action: $Action"
        exit 2
    }
}
