# Runs every test suite: Java API, TypeScript panel, Python agent, C++ bench.
# native tools (docker, mvn, npm) write progress to stderr; Windows PowerShell 5.1 must not treat that as an error
$ErrorActionPreference = 'Continue'
$root = Split-Path $PSScriptRoot -Parent
$failed = @()

function Invoke-Suite($name, $folder, [scriptblock]$command) {
    Write-Host "`n=== $name ===" -ForegroundColor Cyan
    Push-Location (Join-Path $root $folder)
    try { & $command; if ($LASTEXITCODE -ne 0) { $script:failed += $name } }
    finally { Pop-Location }
}

Invoke-Suite 'API (JUnit + Testcontainers)' 'api' { .\mvnw.cmd -q test }
Invoke-Suite 'Web (Vitest)' 'web' { if (-not (Test-Path node_modules)) { npm ci }; npm run typecheck; npm test }
Invoke-Suite 'Agent (pytest)' 'agent' {
    if (-not (Test-Path .venv)) { python -m venv .venv; .\.venv\Scripts\python -m pip install -q -r requirements-dev.txt }
    .\.venv\Scripts\python -m pytest -q
}
Invoke-Suite 'Bench (doctest)' '.' { & "$root\scripts\bench.ps1" }

if ($failed.Count) { Write-Host "`nFAILED: $($failed -join ', ')" -ForegroundColor Red; exit 1 }
Write-Host "`nAll test suites passed." -ForegroundColor Green
