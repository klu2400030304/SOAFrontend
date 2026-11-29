# =====================================================================
#  CertiVerify PS028 - start everything (Windows PowerShell)
#  Opens one labelled window per service, in the right order, and waits
#  for each one to be healthy before starting the next.
#  Run from VS Code terminal:   .\scripts\start-all.ps1
#  (or double-click scripts\start-all.bat)
# =====================================================================
$ErrorActionPreference = 'Continue'
$Root     = Split-Path -Parent $PSScriptRoot
$Backend  = Join-Path $Root 'backend'
$Frontend = Join-Path $Root 'frontend'
$PidFile  = Join-Path $Root 'scripts\.running-pids'

function Fail($msg) { Write-Host "`n[ERROR] $msg" -ForegroundColor Red; Read-Host 'Press Enter to close'; exit 1 }
function Info($msg) { Write-Host $msg -ForegroundColor Cyan }
function Ok($msg)   { Write-Host "  OK  $msg" -ForegroundColor Green }

Info "=== CertiVerify PS028 - starting ==="

# ---- 1. Check tools ----
try { $javaVersion = (& java -version 2>&1 | Select-Object -First 1).ToString() } catch { Fail 'Java was not found. Install JDK 21 and add it to PATH.' }
if ($javaVersion -notmatch '"21') { Fail "Java 21 is required. Found: $javaVersion" }
Ok "Java 21"
if (-not (Get-Command npm -ErrorAction SilentlyContinue)) { Fail 'Node.js / npm was not found. Install Node.js 18 or newer.' }
Ok "Node.js $(node -v)"
if (-not (Get-NetTCPConnection -LocalPort 5432 -State Listen -ErrorAction SilentlyContinue)) {
    Fail 'PostgreSQL is not running on port 5432. Start PostgreSQL and create the databases (database\create-databases.sql).'
}
Ok 'PostgreSQL is listening on port 5432'

# ---- 2. Ports must be free ----
$ports = 8761, 8080, 8081, 8082, 8083, 8084, 5173
$busy = $ports | Where-Object { Get-NetTCPConnection -LocalPort $_ -State Listen -ErrorAction SilentlyContinue }
if ($busy) { Fail "These ports are already in use: $($busy -join ', '). Run scripts\stop-all.bat first." }
Ok 'All ports are free'

# ---- 3. Build backend once (downloads libraries the first time - can take a few minutes) ----
Info "`nBuilding backend with Maven Wrapper (tests skipped for speed; run 'mvnw.cmd test' separately)..."
Push-Location $Backend
& .\mvnw.cmd -q -DskipTests package
$code = $LASTEXITCODE
Pop-Location
if ($code -ne 0) { Fail 'Backend build failed. Scroll up to see the Maven error.' }
Ok 'Backend built'

# ---- 4. Frontend dependencies ----
if (-not (Test-Path (Join-Path $Frontend 'node_modules'))) {
    Info "`nInstalling frontend packages (first run only)..."
    Push-Location $Frontend
    & npm install
    $code = $LASTEXITCODE
    Pop-Location
    if ($code -ne 0) { Fail 'npm install failed.' }
}
Ok 'Frontend packages ready'

# ---- 5. Start services in order ----
Remove-Item $PidFile -ErrorAction SilentlyContinue

function Start-Window($title, $workDir, $command) {
    $p = Start-Process cmd.exe -WorkingDirectory $workDir -PassThru `
        -ArgumentList '/k', "title $title && $command"
    Add-Content $PidFile $p.Id
}

function Wait-Healthy($name, $url, $seconds = 180) {
    Write-Host "  waiting for $name ..." -NoNewline
    $deadline = (Get-Date).AddSeconds($seconds)
    while ((Get-Date) -lt $deadline) {
        try {
            $r = Invoke-WebRequest -UseBasicParsing -Uri $url -TimeoutSec 3
            if ($r.StatusCode -eq 200) { Write-Host ' UP' -ForegroundColor Green; return }
        } catch { }
        Start-Sleep -Seconds 2
        Write-Host '.' -NoNewline
    }
    Write-Host ''
    Fail "$name did not start within $seconds seconds. Look at its window for the error."
}

$services = @(
    @{ Name = 'Eureka Server';        Module = 'eureka-server';        Port = 8761 },
    @{ Name = 'Auth Service';         Module = 'auth-service';         Port = 8081 },
    @{ Name = 'Application Service';  Module = 'application-service';  Port = 8082 },
    @{ Name = 'Certificate Service';  Module = 'certificate-service';  Port = 8083 },
    @{ Name = 'Verification Service'; Module = 'verification-service'; Port = 8084 },
    @{ Name = 'API Gateway';          Module = 'api-gateway';          Port = 8080 }
)

Info "`nStarting services..."
foreach ($s in $services) {
    $jar = Join-Path $Backend "$($s.Module)\target\$($s.Module)-1.0.0.jar"
    if (-not (Test-Path $jar)) { Fail "Jar not found: $jar" }
    Start-Window "CertiVerify - $($s.Name) ($($s.Port))" $Backend "java -jar `"$jar`""
    Wait-Healthy $s.Name "http://localhost:$($s.Port)/actuator/health"
}

Info "`nWaiting 20 seconds so all services appear in Eureka..."
Start-Sleep -Seconds 20

Start-Window 'CertiVerify - Frontend (5173)' $Frontend 'npm run dev'
Wait-Healthy 'Frontend' 'http://localhost:5173'

Write-Host ''
Write-Host '=============================================================' -ForegroundColor Green
Write-Host '  CertiVerify is running'                                       -ForegroundColor Green
Write-Host '  Website ............ http://localhost:5173'
Write-Host '  API Gateway ........ http://localhost:8080'
Write-Host '  Eureka dashboard ... http://localhost:8761'
Write-Host '  Admin login ........ admin@certiverify.local / Admin@12345'
Write-Host '  Stop everything .... scripts\stop-all.bat'
Write-Host '=============================================================' -ForegroundColor Green
Start-Process 'http://localhost:5173'
