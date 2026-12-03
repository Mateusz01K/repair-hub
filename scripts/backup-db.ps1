# Dumps the database to backups/<timestamp>.sql
$ErrorActionPreference = 'Continue'  # docker writes progress to stderr
Set-Location (Split-Path $PSScriptRoot -Parent)
New-Item -ItemType Directory -Force backups | Out-Null
$file = "backups/repairhub-$(Get-Date -Format 'yyyyMMdd-HHmmss').sql"
docker compose exec -T db pg_dump -U repairhub --clean --if-exists repairhub | Out-File -Encoding utf8 $file
Write-Host "Backup written to $file"
