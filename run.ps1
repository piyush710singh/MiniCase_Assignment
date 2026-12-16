$ErrorActionPreference = 'Stop'
New-Item -ItemType Directory -Force test-results | Out-Null
$env:MINICASE_DB = Join-Path (Get-Location) 'test-results\minicase.db'
$env:BASE_URL = 'http://127.0.0.1:8765'
if (Test-Path $env:MINICASE_DB) { Remove-Item -LiteralPath $env:MINICASE_DB }
$server = Start-Process python -ArgumentList '-m','uvicorn','minicase.main:app','--app-dir','app','--host','127.0.0.1','--port','8765' -PassThru -WindowStyle Hidden -RedirectStandardOutput 'test-results\server.out' -RedirectStandardError 'test-results\server.err'
$code = 1
try {
    $ready = $false
    for ($i = 0; $i -lt 30; $i++) {
        try {
            $response = Invoke-WebRequest -NoProxy -TimeoutSec 2 "$env:BASE_URL/health"
            if ($response.StatusCode -eq 200) { $ready = $true; break }
        } catch {}
        Start-Sleep -Milliseconds 300
    }
    if (-not $ready) { throw 'MiniCase did not start. See test-results/server.err.' }
    mvn clean test
    $code = $LASTEXITCODE
} finally {
    Stop-Process -Id $server.Id -ErrorAction SilentlyContinue
}
exit $code
