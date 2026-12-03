# Restores a dump made by backup-db:  .\scripts\restore-db.ps1 backups\repairhub-20261203-120000.sql
param([Parameter(Mandatory)][string]$File)
$ErrorActionPreference = 'Continue'  # docker writes progress to stderr
Set-Location (Split-Path $PSScriptRoot -Parent)
Get-Content -Raw $File | docker compose exec -T db psql -q -U repairhub -d repairhub
Write-Host "Restored $File"
