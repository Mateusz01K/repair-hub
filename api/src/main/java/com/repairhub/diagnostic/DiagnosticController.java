package com.repairhub.diagnostic;

import com.repairhub.workorder.WorkOrder;
import com.repairhub.workorder.WorkOrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * Diagnostics for an order. The path accepts the numeric id or the order number (WO-2026-0007),
 * so the PC agent and the bench can be run with the number printed on the job sheet.
 */
@RestController
@RequestMapping("/api/orders/{orderRef}/diagnostics")
@Transactional(readOnly = true)
public class DiagnosticController {

    private final DiagnosticReportRepository reports;
    private final WorkOrderService orders;

    public DiagnosticController(DiagnosticReportRepository reports, WorkOrderService orders) {
        this.reports = reports;
        this.orders = orders;
    }

    public record DiagnosticRequest(
            @NotNull DiagnosticSource source,
            @NotNull DiagnosticResult overallResult,
            @NotBlank @Size(max = 2000) String summary,
            Map<String, Object> payload) {
    }

    public record DiagnosticResponse(Long id, Long orderId, String orderNumber, DiagnosticSource source,
                                     DiagnosticResult overallResult, String summary, Map<String, Object> payload,
                                     OffsetDateTime createdAt) {

        static DiagnosticResponse from(DiagnosticReport r) {
            return new DiagnosticResponse(r.getId(), r.getOrder().getId(), r.getOrder().getNumber(), r.getSource(),
                    r.getOverallResult(), r.getSummary(), r.getPayload(), r.getCreatedAt());
        }
    }

    @GetMapping
    public List<DiagnosticResponse> list(@PathVariable String orderRef) {
        WorkOrder order = orders.findByRef(orderRef);
        return reports.findByOrderIdOrderByCreatedAtDescIdDesc(order.getId()).stream()
                .map(DiagnosticResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public DiagnosticResponse add(@PathVariable String orderRef, @Valid @RequestBody DiagnosticRequest request) {
        WorkOrder order = orders.findByRef(orderRef);
        orders.requireOpen(order);
        DiagnosticReport report = new DiagnosticReport();
        report.setOrder(order);
        report.setSource(request.source());
        report.setOverallResult(request.overallResult());
        report.setSummary(request.summary().trim());
        if (request.payload() != null) {
            report.setPayload(request.payload());
        }
        return DiagnosticResponse.from(reports.save(report));
    }
}
