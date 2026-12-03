-- One row per work order with the numbers the dashboard and reports need.
CREATE VIEW v_order_summary AS
SELECT o.id,
       o.number,
       o.title,
       o.kind,
       o.status,
       o.priority,
       o.due_date,
       o.created_at,
       o.closed_at,
       c.full_name                                         AS customer_name,
       d.type                                              AS device_type,
       COALESCE(wl.total_minutes, 0)                       AS total_minutes,
       COALESCE(pu.parts_cost, 0)                          AS parts_cost,
       COALESCE(iss.open_issues, 0)                        AS open_issues,
       (o.due_date < CURRENT_DATE
            AND o.status NOT IN ('READY_FOR_PICKUP', 'CLOSED', 'CANCELLED')) AS overdue
FROM work_orders o
         JOIN customers c ON c.id = o.customer_id
         LEFT JOIN devices d ON d.id = o.device_id
         LEFT JOIN (SELECT order_id, SUM(minutes_spent) AS total_minutes
                    FROM work_log_entries
                    GROUP BY order_id) wl ON wl.order_id = o.id
         LEFT JOIN (SELECT u.order_id, SUM(u.quantity * p.unit_price) AS parts_cost
                    FROM part_usages u
                             JOIN parts p ON p.id = u.part_id
                    GROUP BY u.order_id) pu ON pu.order_id = o.id
         LEFT JOIN (SELECT order_id, COUNT(*) AS open_issues
                    FROM issues
                    WHERE status = 'OPEN'
                    GROUP BY order_id) iss ON iss.order_id = o.id;
