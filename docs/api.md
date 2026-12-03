# API

Base URL `http://localhost:8280` (or `http://localhost:5280/api/...` through the panel's nginx).
Interactive docs: **http://localhost:8280/swagger-ui.html**.

## Authentication

| Who | How | Allowed |
|---|---|---|
| Technician / admin | `POST /api/auth/login` → `Authorization: Bearer <jwt>` (8 h) | everything under `/api` (admin only: write parts, technicians) |
| PC agent, test bench | header `X-Api-Key: <MACHINE_API_KEY>` | only `POST /api/orders/{id or number}/diagnostics` |

```bash
TOKEN=$(curl -s localhost:8280/api/auth/login -H 'Content-Type: application/json' \
  -d '{"email":"admin@repairhub.local","password":"admin123"}' | jq -r .token)
curl -s localhost:8280/api/orders?status=IN_PROGRESS -H "Authorization: Bearer $TOKEN"
```

Errors use RFC 7807 problem details:

```json
{ "type": "about:blank", "title": "Conflict", "status": 409,
  "detail": "Cannot move order WO-2026-0010 from NEW to TESTING. Allowed: [DIAGNOSING, CANCELLED]" }
```

| Status | Meaning |
|---|---|
| 400 | validation failed; `errors` lists the fields |
| 401 / 403 | no or wrong token / key; role not allowed |
| 404 | record not found |
| 409 | not allowed in the current state (status transition, closed order, stock too low, duplicate) |
| 422 | a workshop rule is not met yet (e.g. closing without a final cost) |

## Endpoints

| Method | Path | Notes |
|---|---|---|
| POST | `/api/auth/login` | `{email, password}` → `{token, expiresAt, technician}` |
| GET | `/api/auth/me` | current technician |
| GET POST | `/api/customers` | `?q=` search, paging `page`, `size`, `sort` |
| GET PUT DELETE | `/api/customers/{id}` | delete → 409 if the customer has orders or devices |
| GET POST | `/api/devices` | `?customerId=` |
| GET PUT DELETE | `/api/devices/{id}` | |
| GET POST | `/api/technicians` | POST admin only |
| GET PUT | `/api/technicians/{id}` | PUT admin only; deactivate with `active:false` |
| GET POST | `/api/parts` | `?lowStock=true`; POST admin only |
| GET PUT DELETE | `/api/parts/{id}` | admin only for PUT / DELETE |
| GET | `/api/orders` | `?status=&kind=&technicianId=&q=&page=&size=` |
| POST | `/api/orders` | number `WO-<year>-<0001>` is generated |
| GET PATCH | `/api/orders/{id}` | detail with team, allowed transitions, totals |
| POST | `/api/orders/{id}/status` | `{to, comment}` |
| GET | `/api/orders/{id}/history` | status changes |
| GET POST | `/api/orders/{id}/assignments` | `{technicianId, roleInOrder}` |
| DELETE | `/api/orders/{id}/assignments/{technicianId}` | |
| GET POST | `/api/orders/{id}/work-log` | `{minutesSpent, description}` (markdown) |
| GET POST | `/api/orders/{id}/issues` | `{description, proposedSolution}` |
| PATCH | `/api/orders/{id}/issues/{issueId}/resolve` | `{resolutionNote}` |
| GET POST | `/api/orders/{id}/parts` | `{partId, quantity}`, takes parts from stock (row lock) |
| GET POST | `/api/orders/{id or number}/diagnostics` | `{source, overallResult, summary, payload}` |
| GET | `/api/orders/{id}/report` | printable HTML repair report |
| GET | `/api/dashboard` | numbers for the panel's start page |
| GET | `/api/reports/repair-time-by-device-type?days=90` | SQL report, see below |

## Diagnostic report example

```json
POST /api/orders/WO-2026-0007/diagnostics
X-Api-Key: dev-machine-key

{
  "source": "TEST_BENCH",
  "overallResult": "FAIL",
  "summary": "Bench profile charger_19v: FAIL. Avg 19.5 V, ripple 351 mV, 100 samples.",
  "payload": {
    "profile": "charger_19v",
    "stats": { "voltage_avg": 19.503, "ripple_mv": 351 },
    "checks": [
      { "name": "Ripple", "result": "FAIL", "message": "351 mV, limit 200 mV (worn output capacitors?)" }
    ]
  }
}
```

`payload` is stored as PostgreSQL `JSONB`, so it can be queried later, e.g.
`SELECT payload->'stats'->>'ripple_mv' FROM diagnostic_reports WHERE source = 'TEST_BENCH';`

## SQL report: average repair time per device type

Written by hand in `DashboardController` on top of the `v_order_summary` view
(`api/src/main/resources/db/migration/V2__order_summary_view.sql`):

```sql
SELECT d.type                                                                    AS device_type,
       COUNT(*)                                                                  AS closed_orders,
       ROUND(AVG(EXTRACT(EPOCH FROM (o.closed_at - o.created_at)) / 3600)::numeric, 1) AS avg_hours_to_close,
       ROUND(AVG(s.total_minutes)::numeric, 0)                                   AS avg_work_minutes,
       ROUND(AVG(s.parts_cost)::numeric, 2)                                      AS avg_parts_cost
FROM work_orders o
         JOIN devices d ON d.id = o.device_id
         JOIN v_order_summary s ON s.id = o.id
WHERE o.status = 'CLOSED'
  AND o.closed_at >= now() - make_interval(days => :days)
GROUP BY d.type
ORDER BY avg_hours_to_close DESC;
```

Other SQL in the project: the `v_order_summary` view (labour minutes, parts cost, open issues and
an `overdue` flag per order, built from three aggregated subqueries), CHECK constraints for every enum,
and the dashboard queries (orders per status, low stock, hours per technician this month).
