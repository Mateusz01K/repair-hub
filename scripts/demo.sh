#!/usr/bin/env bash
# End-to-end demo: creates an order, runs the PC agent and the bench simulator against it.
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
cd "$root"
api=http://localhost:8280

json() { python3 -c "import json,sys; print(json.load(sys.stdin)$1)"; }
token=$(curl -fs "$api/api/auth/login" -H 'Content-Type: application/json' \
  -d '{"email":"admin@repairhub.local","password":"admin123"}' | json "['token']")
post() { curl -fs "$api$1" -H "Authorization: Bearer $token" -H 'Content-Type: application/json' -d "$2"; }

customer=$(post /api/customers '{"fullName":"Demo Customer","email":"demo@example.com"}' | json "['id']")
device=$(post /api/devices "{\"customerId\":$customer,\"type\":\"LAPTOP\",\"brand\":\"Demo\",\"model\":\"Laptop + charger\"}" | json "['id']")
order=$(post /api/orders "{\"customerId\":$customer,\"deviceId\":$device,\"kind\":\"DIAGNOSTICS\",\"priority\":\"HIGH\",\"title\":\"Demo: laptop and charger check\",\"problemDescription\":\"Created by scripts/demo.sh\"}")
number=$(echo "$order" | json "['number']")
id=$(echo "$order" | json "['id']")
echo "Created order $number"

echo; echo "--- PC agent ---"
PYTHONPATH=agent python3 -m repairhub_agent --order "$number" --laptop

echo; echo "--- Test bench (simulated charger with worn capacitors) ---"
./scripts/bench.sh > /dev/null
./scripts/bench.sh --profile profiles/charger_19v.json --fault ripple --order "$number" | python3 agent/bench_bridge.py

echo; echo "Open http://localhost:5280/#/orders/$id and check the Diagnostics tab."
