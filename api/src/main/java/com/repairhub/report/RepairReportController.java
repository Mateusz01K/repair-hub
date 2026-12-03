package com.repairhub.report;

import com.repairhub.diagnostic.DiagnosticReportRepository;
import com.repairhub.issue.IssueRepository;
import com.repairhub.part.PartDtos.PartUsageResponse;
import com.repairhub.part.PartUsageRepository;
import com.repairhub.workorder.WorkOrderService;
import com.repairhub.worklog.WorkLogRepository;
import java.time.OffsetDateTime;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Printable repair report (HTML). The browser's "Print → Save as PDF" turns it into a PDF for the customer. */
@Controller
public class RepairReportController {

    private final WorkOrderService orders;
    private final WorkLogRepository workLog;
    private final PartUsageRepository partUsages;
    private final DiagnosticReportRepository diagnostics;
    private final IssueRepository issues;

    public RepairReportController(WorkOrderService orders, WorkLogRepository workLog,
                                  PartUsageRepository partUsages, DiagnosticReportRepository diagnostics,
                                  IssueRepository issues) {
        this.orders = orders;
        this.workLog = workLog;
        this.partUsages = partUsages;
        this.diagnostics = diagnostics;
        this.issues = issues;
    }

    @GetMapping(value = "/api/orders/{id}/report", produces = MediaType.TEXT_HTML_VALUE)
    @Transactional(readOnly = true)
    public String report(@PathVariable Long id, Model model) {
        model.addAttribute("order", orders.detail(id));
        model.addAttribute("workLog", workLog.findByOrderId(id));
        model.addAttribute("parts", partUsages.findByOrderId(id).stream().map(PartUsageResponse::from).toList());
        model.addAttribute("diagnostics", diagnostics.findByOrderIdOrderByCreatedAtDescIdDesc(id));
        model.addAttribute("issues", issues.findByOrderId(id));
        model.addAttribute("history", orders.history(id));
        model.addAttribute("generatedAt", OffsetDateTime.now());
        return "repair-report";
    }
}
