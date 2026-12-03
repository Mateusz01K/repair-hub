package com.repairhub.dashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Read-only numbers for the panel, written in plain SQL on top of the v_order_summary view. */
@RestController
public class DashboardController {

    private final NamedParameterJdbcTemplate jdbc;

    public DashboardController(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public record OverdueOrder(Long id, String number, String title, String customerName, String status,
                               LocalDate dueDate) {
    }

    public record LowStockPart(Long id, String sku, String name, int stockQuantity, int minimumQuantity) {
    }

    public record TechnicianHours(Long technicianId, String fullName, String specialization, double hours) {
    }

    public record Dashboard(Map<String, Long> ordersByStatus, long openOrders, long openIssues,
                            List<OverdueOrder> overdueOrders, List<LowStockPart> lowStockParts,
                            List<TechnicianHours> hoursThisMonth) {
    }

    public record RepairTimeRow(String deviceType, long closedOrders, BigDecimal avgHoursToClose,
                                BigDecimal avgWorkMinutes, BigDecimal avgPartsCost) {
    }

    @GetMapping("/api/dashboard")
    public Dashboard dashboard() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        jdbc.query("SELECT status, COUNT(*) AS n FROM work_orders GROUP BY status ORDER BY status",
                rs -> {
                    byStatus.put(rs.getString("status"), rs.getLong("n"));
                });
        long openOrders = byStatus.entrySet().stream()
                .filter(e -> !List.of("CLOSED", "CANCELLED").contains(e.getKey()))
                .mapToLong(Map.Entry::getValue).sum();

        Long openIssues = jdbc.queryForObject("SELECT COUNT(*) FROM issues WHERE status = 'OPEN'",
                Map.of(), Long.class);

        List<OverdueOrder> overdue = jdbc.query("""
                        SELECT id, number, title, customer_name, status, due_date
                        FROM v_order_summary
                        WHERE overdue
                        ORDER BY due_date, number
                        """, Map.of(),
                (rs, i) -> new OverdueOrder(rs.getLong("id"), rs.getString("number"), rs.getString("title"),
                        rs.getString("customer_name"), rs.getString("status"),
                        rs.getObject("due_date", LocalDate.class)));

        List<LowStockPart> lowStock = jdbc.query("""
                        SELECT id, sku, name, stock_quantity, minimum_quantity
                        FROM parts
                        WHERE stock_quantity < minimum_quantity
                        ORDER BY minimum_quantity - stock_quantity DESC, name
                        """, Map.of(),
                (rs, i) -> new LowStockPart(rs.getLong("id"), rs.getString("sku"), rs.getString("name"),
                        rs.getInt("stock_quantity"), rs.getInt("minimum_quantity")));

        List<TechnicianHours> hours = jdbc.query("""
                        SELECT t.id, t.full_name, t.specialization,
                               COALESCE(SUM(w.minutes_spent), 0) / 60.0 AS hours
                        FROM technicians t
                                 LEFT JOIN work_log_entries w
                                           ON w.technician_id = t.id
                                               AND w.created_at >= date_trunc('month', now())
                        WHERE t.active
                        GROUP BY t.id, t.full_name, t.specialization
                        ORDER BY hours DESC, t.full_name
                        """, Map.of(),
                (rs, i) -> new TechnicianHours(rs.getLong("id"), rs.getString("full_name"),
                        rs.getString("specialization"), Math.round(rs.getDouble("hours") * 10) / 10.0));

        return new Dashboard(byStatus, openOrders, openIssues == null ? 0 : openIssues, overdue, lowStock, hours);
    }

    /** Average time from intake to closing per device type, for closed orders of the last N days. */
    @GetMapping("/api/reports/repair-time-by-device-type")
    public List<RepairTimeRow> repairTimeByDeviceType(@RequestParam(defaultValue = "90") int days) {
        return jdbc.query("""
                        SELECT d.type                                                         AS device_type,
                               COUNT(*)                                                       AS closed_orders,
                               ROUND(AVG(EXTRACT(EPOCH FROM (o.closed_at - o.created_at)) / 3600)::numeric, 1)
                                                                                              AS avg_hours_to_close,
                               ROUND(AVG(s.total_minutes)::numeric, 0)                        AS avg_work_minutes,
                               ROUND(AVG(s.parts_cost)::numeric, 2)                           AS avg_parts_cost
                        FROM work_orders o
                                 JOIN devices d ON d.id = o.device_id
                                 JOIN v_order_summary s ON s.id = o.id
                        WHERE o.status = 'CLOSED'
                          AND o.closed_at >= now() - make_interval(days => :days)
                        GROUP BY d.type
                        ORDER BY avg_hours_to_close DESC
                        """, new MapSqlParameterSource("days", Math.max(1, Math.min(days, 3650))),
                (rs, i) -> new RepairTimeRow(rs.getString("device_type"), rs.getLong("closed_orders"),
                        rs.getBigDecimal("avg_hours_to_close"), rs.getBigDecimal("avg_work_minutes"),
                        rs.getBigDecimal("avg_parts_cost")));
    }
}
