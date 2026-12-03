# RepairHub

[![CI](https://github.com/Mateusz01K/repair-hub/actions/workflows/ci.yml/badge.svg)](https://github.com/Mateusz01K/repair-hub/actions/workflows/ci.yml)

Service desk for a small **IT & electronics repair workshop**. A customer brings a laptop, a console
or a broken charger, or orders a custom electronics build. The workshop opens a work order, picks a
small team for it, and documents every step. Diagnostics arrive on their own: a **Python agent**
checks the customer's PC, and a **C++ test bench** (ESP32 + INA219) measures power supplies and
batteries. At the end the customer gets a printable repair report.

![Dashboard](docs/screenshots/dashboard.jpg)

| Order with its team, costs and work log | Diagnostics from the PC agent and the bench |
|---|---|
| ![Order detail](docs/screenshots/order-detail.jpg) | ![Diagnostics](docs/screenshots/diagnostics.jpg) |

| Printable repair report (Print → Save as PDF) |
|---|
| ![Repair report](docs/screenshots/repair-report.jpg) |

## Features

- **Work orders** with a guarded life cycle: `NEW → DIAGNOSING → WAITING_FOR_APPROVAL → IN_PROGRESS ⇄ WAITING_FOR_PARTS → TESTING → READY_FOR_PICKUP → CLOSED` (or `CANCELLED`).
  Invalid moves return 409, and two rules are enforced: no pickup before the work is documented, and no closing without a final cost.
  Every change goes to the status history.
- **A team per order**: technicians with different specializations (software, electronics, hardware service) are assigned with their role in that order.
- **Documentation of the work**: a work log in markdown with time spent, and reported problems with a proposed solution and a resolution.
  An HTML repair report puts it all together.
- **Parts stock**: using a part takes it from stock (row lock against double use), with low-stock alerts.
- **Diagnostics from machines**: the PC agent and the test bench send reports with an API key and the order number. Raw data is stored as PostgreSQL `JSONB`.
- **Dashboard**: orders per status, overdue orders, low stock, and hours logged per technician this month (plain SQL on a view).
- JWT login, roles `ADMIN` / `TECHNICIAN`, and RFC 7807 error responses. Swagger UI is included.

## Tech stack

| Language / tool | Where |
|---|---|
| **Java 17**, Spring Boot 3.5, Spring Security (JWT), JPA | `api/` REST API |
| **SQL**, PostgreSQL 16, Flyway | `api/src/main/resources/db/migration` (schema, view, CHECK constraints), dashboard and report queries |
| **Python 3.9+**, psutil, requests, pytest | `agent/` PC diagnostics agent and bench bridge |
| **C++17**, CMake, doctest | `bench/` measurement filters, profile parser, evaluator, simulator, ESP32 firmware |
| **TypeScript**, **HTML**, **CSS**, Vite, Vitest | `web/` panel without a framework |
| **PowerShell**, **Bash** | `scripts/` start, test, demo, backup and restore |
| **UML** (Mermaid) | `docs/uml/` use cases, classes, states, sequence, deployment |
| Docker Compose, nginx, **GitHub Actions** | `docker-compose.yml`, `.github/workflows/ci.yml` |

```mermaid
flowchart LR
    browser[Browser] --> web[web: nginx + TS panel] -->|/api| api[api: Spring Boot]
    agent[PC agent - Python] -->|X-Api-Key| api
    bench[Test bench - C++ / ESP32] -->|USB JSON lines| bridge[bench_bridge.py] -->|X-Api-Key| api
    api --> db[(PostgreSQL)]
```

## Quick start

Requirements: Docker. Python 3.9+ is needed for the agent.

```powershell
git clone https://github.com/Mateusz01K/repair-hub.git
cd repair-hub
.\scripts\dev.ps1          # or ./scripts/dev.sh
```

- Panel: http://localhost:5280. Log in as `admin@repairhub.local` / `admin123` (admin) or `piotr@repairhub.local` / `tech123`.
- API docs: http://localhost:8280/swagger-ui.html
- The `dev` profile loads sample data: 5 technicians, 8 customers, 14 orders in every status, and parts with low stock.

### Demo: diagnostics end to end

```powershell
.\scripts\demo.ps1         # or ./scripts/demo.sh
```

The demo creates a new order through the API and then:
- runs the **PC agent** on your machine against it;
- runs the **bench simulator** with a "worn capacitors" fault, piped into the bridge.

Open the order's *Diagnostics* tab to see both reports.

Run them by hand:

```powershell
cd agent; pip install -r requirements-dev.txt; cd ..
$env:PYTHONPATH = "agent"
python -m repairhub_agent --order WO-2026-0007 --laptop     # --dry-run prints the JSON instead
.\scripts\bench.ps1 --profile profiles/charger_19v.json --fault ripple --order WO-2026-0007 | python agent\bench_bridge.py
```

Bench profiles are `charger_19v`, `usb_5v` and `cell_18650`. Faults are `none`, `low_voltage`, `ripple`, `overcurrent` and `worn_cell`.

## Tests

```powershell
.\scripts\test-all.ps1     # or ./scripts/test-all.sh
```

| Suite | Count | Notes |
|---|---|---|
| API: JUnit 5, MockMvc, Testcontainers | 47 | state machine, life cycle rules, stock, API key, roles, report |
| Web: Vitest | 14 | API client, status helpers, safe markdown |
| Agent: pytest | 21 | every check, CLI, HTTP (mocked), bench bridge |
| Bench: doctest | 23 cases | filters, profile parser, evaluator, simulated faults |

The C++ part builds inside Docker when there is no local compiler (`scripts/bench.ps1`).
GitHub Actions runs every suite on each push.

## Project structure

```
api/        Spring Boot API (feature packages: workorder, worklog, issue, part, diagnostic, report, ...)
web/        TypeScript panel (src/views, src/lib), nginx config, Dockerfile
agent/      repairhub_agent package (collector, checks, client, cli, bench_bridge), tests
bench/      core/ (portable library), sim/ (bench-sim), firmware/ (ESP32, PlatformIO), tests/, profiles/
scripts/    dev, test-all, bench, demo, backup-db, restore-db (.ps1 and .sh)
docs/       api.md, uml/, hardware/ (wiring, bill of materials), screenshots/
```

More detail:
- [docs/api.md](docs/api.md): endpoints, error codes and the SQL report.
- [docs/uml](docs/uml): diagrams.
- [docs/hardware](docs/hardware/wiring.md): bench wiring and parts list.

## Possible next steps

- Email or SMS to the customer when the order is ready for pickup.
- Customer-facing status page via a link with a one-time token.
- Photo attachments in the work log (before and after the repair).
- Build the ESP32 firmware in CI with PlatformIO, and add a KiCad schematic of the bench.
