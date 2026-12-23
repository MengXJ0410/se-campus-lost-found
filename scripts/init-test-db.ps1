param(
    [string]$MysqlExe = "",
    [string]$DbHost = "127.0.0.1",
    [int]$Port = 13307,
    [string]$User = "root",
    [string]$Password = ""
)

# Re-initialize the automated test database campus_lost_found_test with schema.sql + seed.sql.
# Only the database name is replaced; generated SQL files are stored in .local/test-db (ignored by git).
# NOTE: keep this script ASCII-only so Windows PowerShell 5.1 parses it correctly without a BOM.

$ErrorActionPreference = "Stop"
$repoRoot = (Resolve-Path (Join-Path $PSScriptRoot "..")).Path

if (-not $MysqlExe) {
    $cmd = Get-Command mysql -ErrorAction SilentlyContinue
    if ($cmd) {
        $MysqlExe = $cmd.Source
    } else {
        $MysqlExe = "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe"
    }
}
if (-not (Test-Path $MysqlExe)) {
    throw "mysql client not found: $MysqlExe. Use -MysqlExe to specify its path."
}

$outDir = Join-Path $repoRoot ".local\test-db"
New-Item -ItemType Directory -Force -Path $outDir | Out-Null

function Convert-SqlForTestDb([string]$sourcePath, [string]$targetPath) {
    if (-not (Test-Path $sourcePath)) { throw "SQL file not found: $sourcePath" }
    $content = Get-Content $sourcePath -Raw -Encoding UTF8
    $content = $content -replace 'campus_lost_found(?!_test)', 'campus_lost_found_test'
    Set-Content -Path $targetPath -Value $content -Encoding UTF8
    return $targetPath.Replace('\', '/')
}

$schemaTest = Convert-SqlForTestDb (Join-Path $repoRoot "database\schema.sql") (Join-Path $outDir "schema-test.sql")
$seedTest = Convert-SqlForTestDb (Join-Path $repoRoot "database\seed.sql") (Join-Path $outDir "seed-test.sql")

$mysqlArgs = @("--host=$DbHost", "--port=$Port", "--user=$User", "--default-character-set=utf8mb4")
if ($Password) {
    $env:MYSQL_PWD = $Password
} else {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}

try {
    Write-Host "Initializing test database campus_lost_found_test ($DbHost`:$Port) ..."
    & $MysqlExe @mysqlArgs "--execute=source $schemaTest"
    if ($LASTEXITCODE -ne 0) { throw "Failed to execute test schema script (exit code $LASTEXITCODE)" }
    & $MysqlExe @mysqlArgs "--execute=source $seedTest"
    if ($LASTEXITCODE -ne 0) { throw "Failed to execute test seed script (exit code $LASTEXITCODE)" }

    $checkSql = "SELECT (SELECT COUNT(*) FROM sys_user) AS users, (SELECT COUNT(*) FROM category) AS categories, (SELECT COUNT(*) FROM campus_location) AS locations, (SELECT COUNT(*) FROM item_post) AS posts, (SELECT COUNT(*) FROM claim_application) AS claims;"
    & $MysqlExe @mysqlArgs "--database=campus_lost_found_test" "--execute=$checkSql"
    if ($LASTEXITCODE -ne 0) { throw "Test database verification failed" }
    Write-Host "Test database campus_lost_found_test initialized."
} finally {
    Remove-Item Env:MYSQL_PWD -ErrorAction SilentlyContinue
}
