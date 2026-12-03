# Deployment

```mermaid
flowchart LR
    browser[Browser] -->|:5280| web
    agentpc[PC agent on a customer device] -->|:8280 X-Api-Key| api
    benchhw[ESP32 test bench] -->|USB serial| bridge[bench_bridge.py] -->|:8280 X-Api-Key| api

    subgraph docker[docker compose]
        web[web<br/>nginx + built TypeScript panel]
        api[api<br/>Spring Boot, Java 17]
        db[(db<br/>PostgreSQL 16)]
        web -->|/api proxy| api
        api -->|JDBC, Flyway| db
    end
```

| Container | Image | Host port |
|---|---|---|
| web | nginx:1.27-alpine (multi-stage build from node:22) | 5280 |
| api | eclipse-temurin:17-jre-alpine (multi-stage build from maven) | 8280 |
| db | postgres:16-alpine, named volume `db-data` | 5480 |
