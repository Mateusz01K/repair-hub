# Diagnostics flow

```mermaid
sequenceDiagram
    autonumber
    actor T as Technician
    participant P as Web panel
    participant A as PC agent (Python)
    participant S as Test bench (ESP32 / bench-sim)
    participant B as bench_bridge.py
    participant API as RepairHub API
    participant DB as PostgreSQL

    T->>A: python -m repairhub_agent --order WO-2026-0007
    A->>A: collect CPU, RAM, disks, battery, temperatures
    A->>A: run checks -> PASS / WARN / FAIL
    A->>API: POST /api/orders/WO-2026-0007/diagnostics (X-Api-Key)
    API->>DB: INSERT diagnostic_reports (payload as JSONB)
    API-->>A: 201 Created

    T->>S: start charger_19v WO-2026-0007
    loop every 100 ms
        S->>B: {"type":"measurement", ...}
    end
    S->>B: {"type":"summary","result":"FAIL", ...}
    B->>API: POST /api/orders/WO-2026-0007/diagnostics (X-Api-Key)
    API->>DB: INSERT diagnostic_reports

    T->>P: open order, Diagnostics tab
    P->>API: GET /api/orders/7/diagnostics (Bearer JWT)
    API-->>P: reports with checks
```
