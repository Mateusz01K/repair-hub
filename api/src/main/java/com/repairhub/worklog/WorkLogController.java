package com.repairhub.worklog;

import com.repairhub.security.CurrentTechnician;
import com.repairhub.technician.Specialization;
import com.repairhub.workorder.WorkOrderService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders/{orderId}/work-log")
@Transactional(readOnly = true)
public class WorkLogController {

    private final WorkLogRepository workLog;
    private final WorkOrderService orders;
    private final CurrentTechnician currentTechnician;

    public WorkLogController(WorkLogRepository workLog, WorkOrderService orders,
                             CurrentTechnician currentTechnician) {
        this.workLog = workLog;
        this.orders = orders;
        this.currentTechnician = currentTechnician;
    }

    public record WorkLogRequest(@Min(1) @Max(1440) int minutesSpent, @NotBlank String description) {
    }

    public record WorkLogResponse(Long id, Long technicianId, String technicianName,
                                  Specialization specialization, int minutesSpent, String description,
                                  OffsetDateTime createdAt) {

        static WorkLogResponse from(WorkLogEntry e) {
            return new WorkLogResponse(e.getId(), e.getTechnician().getId(), e.getTechnician().getFullName(),
                    e.getTechnician().getSpecialization(), e.getMinutesSpent(), e.getDescription(),
                    e.getCreatedAt());
        }
    }

    @GetMapping
    public List<WorkLogResponse> list(@PathVariable Long orderId) {
        orders.find(orderId);
        return workLog.findByOrderId(orderId).stream().map(WorkLogResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public WorkLogResponse add(@PathVariable Long orderId, @Valid @RequestBody WorkLogRequest request) {
        WorkLogEntry entry = new WorkLogEntry();
        entry.setOrder(orders.findOpen(orderId));
        entry.setTechnician(currentTechnician.require());
        entry.setMinutesSpent(request.minutesSpent());
        entry.setDescription(request.description().trim());
        return WorkLogResponse.from(workLog.save(entry));
    }
}
