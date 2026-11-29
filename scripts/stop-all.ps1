# CertiVerify PS028 - stop everything started by start-all (and anything left on our ports).
$Root    = Split-Path -Parent $PSScriptRoot
$PidFile = Join-Path $Root 'scripts\.running-pids'

if (Test-Path $PidFile) {
    foreach ($id in Get-Content $PidFile) {
        if ($id) { & taskkill /PID $id /T /F 2>$null | Out-Null }
    }
    Remove-Item $PidFile -ErrorAction SilentlyContinue
}

$ports = 8761, 8080, 8081, 8082, 8083, 8084, 5173
foreach ($port in $ports) {
    $conns = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    foreach ($c in $conns) {
        try {
            Stop-Process -Id $c.OwningProcess -Force -ErrorAction Stop
            Write-Host "Stopped process on port $port" -ForegroundColor Yellow
        } catch { }
    }
}
Write-Host 'All CertiVerify services are stopped.' -ForegroundColor Green
