# End-to-end demo: creates an order through the API, runs the PC agent on this machine against it,
# runs the bench simulator with a ripple fault, then opens the order in the panel.
$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot -Parent
Set-Location $root
$api = 'http://localhost:8280'

$login = Invoke-RestMethod "$api/api/auth/login" -Method Post -ContentType 'application/json' `
    -Body '{"email":"admin@repairhub.local","password":"admin123"}'
$headers = @{ Authorization = "Bearer $($login.token)" }
function Send-Json($path, $body) {
    Invoke-RestMethod "$api$path" -Method Post -Headers $headers -ContentType 'application/json' `
        -Body ($body | ConvertTo-Json)
}

$customer = Send-Json '/api/customers' @{ fullName = 'Demo Customer'; email = 'demo@example.com' }
$device = Send-Json '/api/devices' @{ customerId = $customer.id; type = 'LAPTOP'; brand = 'Demo'; model = 'Laptop + charger' }
$order = Send-Json '/api/orders' @{
    customerId = $customer.id; deviceId = $device.id; kind = 'DIAGNOSTICS'; priority = 'HIGH'
    title = 'Demo: laptop and charger check'; problemDescription = 'Created by scripts/demo.ps1'
}
Write-Host "Created order $($order.number)"

# Python and Docker write progress to stderr; in Windows PowerShell 5.1 that must not stop the script
$ErrorActionPreference = 'Continue'
Write-Host "`n--- PC agent ---"
$python = if (Test-Path agent\.venv\Scripts\python.exe) { 'agent\.venv\Scripts\python.exe' } else { 'python' }
$env:PYTHONPATH = Join-Path $root 'agent'
& $python -m repairhub_agent --order $order.number --laptop

Write-Host "`n--- Test bench (simulated charger with worn capacitors) ---"
& "$root\scripts\bench.ps1" | Out-Null
& "$root\scripts\bench.ps1" --profile profiles/charger_19v.json --fault ripple --order $order.number |
    & $python agent\bench_bridge.py

Write-Host "`nOpen http://localhost:5280/#/orders/$($order.id) and check the Diagnostics tab."
