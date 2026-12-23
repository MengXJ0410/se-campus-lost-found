param(
    [Parameter(Mandatory = $true)]
    [string]$LogPath
)

$Host.UI.RawUI.WindowTitle = "后端数据流监控 - 量寻失物招领"
Write-Host "============================================================" -ForegroundColor Cyan
Write-Host " 后端数据流监控（API 请求/响应 + SQL 执行日志）" -ForegroundColor Cyan
Write-Host " 日志文件: $LogPath"
Write-Host " 提示: 在浏览器里操作页面，这里会实时滚动显示后端数据流。"
Write-Host "       关闭本监控窗口不会影响主启动器；从主菜单退出/重启会一并清理。"
Write-Host "============================================================" -ForegroundColor Cyan
if (-not (Test-Path -LiteralPath $LogPath)) {
    Write-Host "等待后端日志生成..." -ForegroundColor Yellow
}
while (-not (Test-Path -LiteralPath $LogPath)) {
    Start-Sleep -Milliseconds 500
}
Get-Content -LiteralPath $LogPath -Encoding UTF8 -Tail 20 -Wait
