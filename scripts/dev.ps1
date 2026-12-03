# Starts the whole stack (PostgreSQL, API, web panel) in Docker and waits until it is healthy.
$ErrorActionPreference = 'Continue'  # docker writes progress to stderr
Set-Location (Split-Path $PSScriptRoot -Parent)

docker info *> $null
if ($LASTEXITCODE -ne 0) {
    Write-Host 'Docker is not running. Starting Docker Desktop...'
    Start-Process 'C:\Program Files\Docker\Docker\Docker Desktop.exe'
    do { Start-Sleep -Seconds 3; docker info *> $null } until ($LASTEXITCODE -eq 0)
}
if (-not (Test-Path .env)) { Copy-Item .env.example .env; Write-Host 'Created .env from .env.example' }

docker compose up --build -d
if ($LASTEXITCODE -ne 0) { throw 'docker compose failed' }

Write-Host 'Waiting for the API...'
$deadline = (Get-Date).AddMinutes(3)
while ((Get-Date) -lt $deadline) {
    try {
        if ((Invoke-RestMethod http://localhost:8280/actuator/health).status -eq 'UP') { break }
    } catch { }
    Start-Sleep -Seconds 2
}

Write-Host ''
Write-Host 'RepairHub is running:'
Write-Host '  Panel    http://localhost:5280   (admin@repairhub.local / admin123)'
Write-Host '  API      http://localhost:8280/swagger-ui.html'
Write-Host '  Database localhost:5480 (repairhub / repairhub)'
