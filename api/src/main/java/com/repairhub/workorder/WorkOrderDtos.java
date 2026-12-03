package com.repairhub.workorder;

import com.repairhub.device.DeviceType;
import com.repairhub.technician.Specialization;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Set;

public final class WorkOrderDtos {

    private WorkOrderDtos() {
    }

    public record CreateOrderRequest(
            @NotNull Long customerId,
            Long deviceId,
            @NotNull WorkOrderKind kind,
            @NotBlank @Size(max = 160) String title,
            @NotBlank String problemDescription,
            Priority priority,
            @DecimalMin("0.00") BigDecimal estimatedCost,
            LocalDate dueDate) {
    }

    /** Every field is optional; only the ones sent are changed. */
    public record UpdateOrderRequest(
            @Size(max = 160) String title,
            String problemDescription,
            Priority priority,
            @DecimalMin("0.00") BigDecimal estimatedCost,
            @DecimalMin("0.00") BigDecimal finalCost,
            LocalDate dueDate) {
    }

    public record StatusChangeRequest(@NotNull WorkOrderStatus to, @Size(max = 1000) String comment) {
    }

    public record AssignmentRequest(@NotNull Long technicianId, @NotBlank @Size(max = 80) String roleInOrder) {
    }

    public record OrderListItem(Long id, String number, String title, WorkOrderKind kind, WorkOrderStatus status,
                                Priority priority, Long customerId, String customerName, String deviceLabel,
                                LocalDate dueDate, boolean overdue, OffsetDateTime createdAt) {

        static OrderListItem from(WorkOrder o) {
            return new OrderListItem(o.getId(), o.getNumber(), o.getTitle(), o.getKind(), o.getStatus(),
                    o.getPriority(), o.getCustomer().getId(), o.getCustomer().getFullName(),
                    o.getDevice() == null ? null : o.getDevice().label(), o.getDueDate(), o.isOverdue(),
                    o.getCreatedAt());
        }
    }

    public record CustomerSummary(Long id, String fullName, String email, String phone, String companyName) {
    }

    public record DeviceSummary(Long id, DeviceType type, String brand, String model, String serialNumber,
                                String label) {
    }

    public record AssignmentResponse(Long technicianId, String fullName, Specialization specialization,
                                     String roleInOrder, OffsetDateTime assignedAt) {

        static AssignmentResponse from(OrderAssignment a) {
            return new AssignmentResponse(a.getTechnician().getId(), a.getTechnician().getFullName(),
                    a.getTechnician().getSpecialization(), a.getRoleInOrder(), a.getAssignedAt());
        }
    }

    public record OrderDetail(Long id, String number, WorkOrderKind kind, String title, String problemDescription,
                              WorkOrderStatus status, Priority priority, BigDecimal estimatedCost,
                              BigDecimal finalCost, LocalDate dueDate, boolean overdue, OffsetDateTime createdAt,
                              OffsetDateTime closedAt, CustomerSummary customer, DeviceSummary device,
                              List<AssignmentResponse> team, Set<WorkOrderStatus> allowedTransitions,
                              long totalMinutes, BigDecimal partsCost, long openIssues) {
    }

    public record HistoryResponse(Long id, WorkOrderStatus fromStatus, WorkOrderStatus toStatus,
                                  String changedBy, String comment, OffsetDateTime changedAt) {

        static HistoryResponse from(StatusHistoryEntry h) {
            return new HistoryResponse(h.getId(), h.getFromStatus(), h.getToStatus(),
                    h.getChangedBy() == null ? null : h.getChangedBy().getFullName(), h.getComment(),
                    h.getChangedAt());
        }
    }
}
