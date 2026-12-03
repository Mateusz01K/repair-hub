-- RepairHub schema: customers, devices, technicians, work orders and everything
-- documented while an order is being worked on.

CREATE TABLE customers (
    id            BIGSERIAL PRIMARY KEY,
    full_name     VARCHAR(120) NOT NULL,
    email         VARCHAR(160),
    phone         VARCHAR(40),
    company_name  VARCHAR(160),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE devices (
    id             BIGSERIAL PRIMARY KEY,
    customer_id    BIGINT       NOT NULL REFERENCES customers (id),
    type           VARCHAR(30)  NOT NULL
        CHECK (type IN ('LAPTOP', 'DESKTOP', 'PHONE', 'CONSOLE', 'PERIPHERAL', 'CUSTOM_ELECTRONICS', 'OTHER')),
    brand          VARCHAR(80),
    model          VARCHAR(120),
    serial_number  VARCHAR(80),
    notes          TEXT
);
CREATE INDEX idx_devices_customer ON devices (customer_id);

CREATE TABLE technicians (
    id              BIGSERIAL PRIMARY KEY,
    full_name       VARCHAR(120) NOT NULL,
    email           VARCHAR(160) NOT NULL UNIQUE,
    specialization  VARCHAR(30)  NOT NULL
        CHECK (specialization IN ('SOFTWARE', 'ELECTRONICS', 'HARDWARE_SERVICE')),
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    password_hash   VARCHAR(100) NOT NULL,
    role            VARCHAR(20)  NOT NULL DEFAULT 'TECHNICIAN'
        CHECK (role IN ('ADMIN', 'TECHNICIAN'))
);

CREATE TABLE work_orders (
    id                   BIGSERIAL PRIMARY KEY,
    number               VARCHAR(20)   NOT NULL UNIQUE,
    customer_id          BIGINT        NOT NULL REFERENCES customers (id),
    device_id            BIGINT        REFERENCES devices (id),
    kind                 VARCHAR(20)   NOT NULL
        CHECK (kind IN ('REPAIR', 'DIAGNOSTICS', 'CUSTOM_BUILD', 'SOFTWARE')),
    title                VARCHAR(160)  NOT NULL,
    problem_description  TEXT          NOT NULL,
    status               VARCHAR(30)   NOT NULL DEFAULT 'NEW'
        CHECK (status IN ('NEW', 'DIAGNOSING', 'WAITING_FOR_APPROVAL', 'IN_PROGRESS', 'WAITING_FOR_PARTS',
                          'TESTING', 'READY_FOR_PICKUP', 'CLOSED', 'CANCELLED')),
    priority             VARCHAR(10)   NOT NULL DEFAULT 'NORMAL'
        CHECK (priority IN ('LOW', 'NORMAL', 'HIGH', 'URGENT')),
    estimated_cost       NUMERIC(10, 2),
    final_cost           NUMERIC(10, 2),
    due_date             DATE,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    closed_at            TIMESTAMPTZ
);
CREATE INDEX idx_work_orders_status ON work_orders (status);
CREATE INDEX idx_work_orders_customer ON work_orders (customer_id);

CREATE TABLE order_assignments (
    order_id       BIGINT      NOT NULL REFERENCES work_orders (id) ON DELETE CASCADE,
    technician_id  BIGINT      NOT NULL REFERENCES technicians (id),
    role_in_order  VARCHAR(80) NOT NULL,
    assigned_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (order_id, technician_id)
);

CREATE TABLE work_log_entries (
    id             BIGSERIAL PRIMARY KEY,
    order_id       BIGINT      NOT NULL REFERENCES work_orders (id) ON DELETE CASCADE,
    technician_id  BIGINT      NOT NULL REFERENCES technicians (id),
    minutes_spent  INTEGER     NOT NULL CHECK (minutes_spent > 0 AND minutes_spent <= 1440),
    description    TEXT        NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_work_log_order ON work_log_entries (order_id);

CREATE TABLE issues (
    id                 BIGSERIAL PRIMARY KEY,
    order_id           BIGINT      NOT NULL REFERENCES work_orders (id) ON DELETE CASCADE,
    reported_by        BIGINT      NOT NULL REFERENCES technicians (id),
    description        TEXT        NOT NULL,
    proposed_solution  TEXT,
    status             VARCHAR(10) NOT NULL DEFAULT 'OPEN' CHECK (status IN ('OPEN', 'RESOLVED')),
    resolution_note    TEXT,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    resolved_at        TIMESTAMPTZ
);
CREATE INDEX idx_issues_order ON issues (order_id);

CREATE TABLE parts (
    id                BIGSERIAL PRIMARY KEY,
    sku               VARCHAR(40)    NOT NULL UNIQUE,
    name              VARCHAR(160)   NOT NULL,
    category          VARCHAR(60)    NOT NULL,
    stock_quantity    INTEGER        NOT NULL DEFAULT 0 CHECK (stock_quantity >= 0),
    minimum_quantity  INTEGER        NOT NULL DEFAULT 0 CHECK (minimum_quantity >= 0),
    unit_price        NUMERIC(10, 2) NOT NULL CHECK (unit_price >= 0)
);

CREATE TABLE part_usages (
    id        BIGSERIAL PRIMARY KEY,
    order_id  BIGINT      NOT NULL REFERENCES work_orders (id) ON DELETE CASCADE,
    part_id   BIGINT      NOT NULL REFERENCES parts (id),
    quantity  INTEGER     NOT NULL CHECK (quantity > 0),
    used_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_part_usages_order ON part_usages (order_id);

CREATE TABLE diagnostic_reports (
    id              BIGSERIAL PRIMARY KEY,
    order_id        BIGINT      NOT NULL REFERENCES work_orders (id) ON DELETE CASCADE,
    source          VARCHAR(20) NOT NULL CHECK (source IN ('PC_AGENT', 'TEST_BENCH')),
    overall_result  VARCHAR(10) NOT NULL CHECK (overall_result IN ('PASS', 'WARN', 'FAIL')),
    summary         TEXT        NOT NULL,
    payload         JSONB       NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_diagnostics_order ON diagnostic_reports (order_id);

CREATE TABLE status_history (
    id           BIGSERIAL PRIMARY KEY,
    order_id     BIGINT      NOT NULL REFERENCES work_orders (id) ON DELETE CASCADE,
    from_status  VARCHAR(30),
    to_status    VARCHAR(30) NOT NULL,
    changed_by   BIGINT      REFERENCES technicians (id),
    comment      TEXT,
    changed_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_status_history_order ON status_history (order_id);
