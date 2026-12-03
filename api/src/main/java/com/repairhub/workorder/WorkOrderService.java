package com.repairhub.workorder;

import com.repairhub.common.BusinessRuleException;
import com.repairhub.common.ConflictException;
import com.repairhub.common.Money;
import com.repairhub.common.NotFoundException;
import com.repairhub.customer.Customer;
import com.repairhub.customer.CustomerRepository;
import com.repairhub.device.Device;
import com.repairhub.device.DeviceRepository;
import com.repairhub.diagnostic.DiagnosticReportRepository;
import com.repairhub.diagnostic.DiagnosticResult;
import com.repairhub.issue.IssueRepository;
import com.repairhub.issue.IssueStatus;
import com.repairhub.part.PartUsageRepository;
import com.repairhub.security.CurrentTechnician;
import com.repairhub.technician.Technician;
import com.repairhub.technician.TechnicianRepository;
import com.repairhub.workorder.WorkOrderDtos.AssignmentRequest;
import com.repairhub.workorder.WorkOrderDtos.AssignmentResponse;
import com.repairhub.workorder.WorkOrderDtos.CreateOrderRequest;
import com.repairhub.workorder.WorkOrderDtos.CustomerSummary;
import com.repairhub.workorder.WorkOrderDtos.DeviceSummary;
import com.repairhub.workorder.WorkOrderDtos.OrderDetail;
import com.repairhub.workorder.WorkOrderDtos.UpdateOrderRequest;
import com.repairhub.worklog.WorkLogRepository;
import jakarta.persistence.criteria.Subquery;
import java.time.OffsetDateTime;
import java.time.Year;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class WorkOrderService {

    private final WorkOrderRepository orders;
    private final CustomerRepository customers;
    private final DeviceRepository devices;
    private final TechnicianRepository technicians;
    private final OrderAssignmentRepository assignments;
    private final StatusHistoryRepository history;
    private final WorkLogRepository workLog;
    private final DiagnosticReportRepository diagnostics;
    private final PartUsageRepository partUsages;
    private final IssueRepository issues;
    private final CurrentTechnician currentTechnician;

    public WorkOrderService(WorkOrderRepository orders, CustomerRepository customers, DeviceRepository devices,
                            TechnicianRepository technicians, OrderAssignmentRepository assignments,
                            StatusHistoryRepository history, WorkLogRepository workLog,
                            DiagnosticReportRepository diagnostics, PartUsageRepository partUsages,
                            IssueRepository issues, CurrentTechnician currentTechnician) {
        this.orders = orders;
        this.customers = customers;
        this.devices = devices;
        this.technicians = technicians;
        this.assignments = assignments;
        this.history = history;
        this.workLog = workLog;
        this.diagnostics = diagnostics;
        this.partUsages = partUsages;
        this.issues = issues;
        this.currentTechnician = currentTechnician;
    }

    // ---- lookups used by other modules -------------------------------------------------------

    public WorkOrder find(Long id) {
        return orders.findWithDetailsById(id).orElseThrow(() -> new NotFoundException("Work order", id));
    }

    /** Accepts a numeric id or an order number such as WO-2026-0007. */
    public WorkOrder findByRef(String ref) {
        if (ref.chars().allMatch(Character::isDigit)) {
            return find(Long.valueOf(ref));
        }
        return orders.findByNumber(ref.trim().toUpperCase())
                .orElseThrow(() -> new NotFoundException("Work order", ref));
    }

    public WorkOrder findOpen(Long id) {
        WorkOrder order = find(id);
        requireOpen(order);
        return order;
    }

    public void requireOpen(WorkOrder order) {
        if (order.getStatus().isFinished()) {
            throw new ConflictException("Order " + order.getNumber() + " is " + order.getStatus()
                    + " and cannot be changed");
        }
    }

    // ---- queries -----------------------------------------------------------------------------

    public Page<WorkOrder> search(WorkOrderStatus status, WorkOrderKind kind, Long technicianId, String q,
                                  Pageable pageable) {
        Specification<WorkOrder> spec = (root, query, cb) -> cb.conjunction();
        if (status != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
        }
        if (kind != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("kind"), kind));
        }
        if (technicianId != null) {
            spec = spec.and((root, query, cb) -> {
                Subquery<Long> sub = query.subquery(Long.class);
                var a = sub.from(OrderAssignment.class);
                sub.select(a.get("id").get("orderId"))
                        .where(cb.equal(a.get("id").get("technicianId"), technicianId));
                return root.get("id").in(sub);
            });
        }
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase() + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("number")), like),
                    cb.like(cb.lower(root.get("title")), like),
                    cb.like(cb.lower(root.join("customer").get("fullName")), like)));
        }
        return orders.findAll(spec, pageable);
    }

    public OrderDetail detail(Long id) {
        WorkOrder o = find(id);
        Customer c = o.getCustomer();
        Device d = o.getDevice();
        List<AssignmentResponse> team = assignments.findByOrderId(id).stream().map(AssignmentResponse::from).toList();
        return new OrderDetail(o.getId(), o.getNumber(), o.getKind(), o.getTitle(), o.getProblemDescription(),
                o.getStatus(), o.getPriority(), o.getEstimatedCost(), o.getFinalCost(), o.getDueDate(),
                o.isOverdue(), o.getCreatedAt(), o.getClosedAt(),
                new CustomerSummary(c.getId(), c.getFullName(), c.getEmail(), c.getPhone(), c.getCompanyName()),
                d == null ? null : new DeviceSummary(d.getId(), d.getType(), d.getBrand(), d.getModel(),
                        d.getSerialNumber(), d.label()),
                team, o.getStatus().allowedTransitions(), workLog.totalMinutes(id),
                Money.of(partUsages.partsCost(id)), issues.countByOrderIdAndStatus(id, IssueStatus.OPEN));
    }

    public List<StatusHistoryEntry> history(Long id) {
        find(id);
        return history.findByOrderId(id);
    }

    // ---- commands ----------------------------------------------------------------------------

    @Transactional
    public WorkOrder create(CreateOrderRequest request) {
        Customer customer = customers.findById(request.customerId())
                .orElseThrow(() -> new NotFoundException("Customer", request.customerId()));
        Device device = null;
        if (request.deviceId() != null) {
            device = devices.findById(request.deviceId())
                    .orElseThrow(() -> new NotFoundException("Device", request.deviceId()));
            if (!Objects.equals(device.getCustomer().getId(), customer.getId())) {
                throw new BusinessRuleException("Device " + device.getId() + " does not belong to this customer");
            }
        } else if (request.kind() != WorkOrderKind.CUSTOM_BUILD && request.kind() != WorkOrderKind.SOFTWARE) {
            throw new BusinessRuleException("A " + request.kind() + " order needs a device");
        }

        WorkOrder order = new WorkOrder();
        order.setNumber(nextNumber());
        order.setCustomer(customer);
        order.setDevice(device);
        order.setKind(request.kind());
        order.setTitle(request.title().trim());
        order.setProblemDescription(request.problemDescription().trim());
        order.setPriority(request.priority() == null ? Priority.NORMAL : request.priority());
        order.setEstimatedCost(request.estimatedCost());
        order.setDueDate(request.dueDate());
        orders.save(order);
        record(order, null, WorkOrderStatus.NEW, "Order created");
        return order;
    }

    @Transactional
    public WorkOrder update(Long id, UpdateOrderRequest request) {
        WorkOrder order = findOpen(id);
        if (request.title() != null && !request.title().isBlank()) {
            order.setTitle(request.title().trim());
        }
        if (request.problemDescription() != null && !request.problemDescription().isBlank()) {
            order.setProblemDescription(request.problemDescription().trim());
        }
        if (request.priority() != null) {
            order.setPriority(request.priority());
        }
        if (request.estimatedCost() != null) {
            order.setEstimatedCost(request.estimatedCost());
        }
        if (request.finalCost() != null) {
            order.setFinalCost(request.finalCost());
        }
        if (request.dueDate() != null) {
            order.setDueDate(request.dueDate());
        }
        return order;
    }

    @Transactional
    public WorkOrder changeStatus(Long id, WorkOrderStatus target, String comment) {
        WorkOrder order = find(id);
        WorkOrderStatus current = order.getStatus();
        if (!current.canMoveTo(target)) {
            throw new ConflictException("Cannot move order " + order.getNumber() + " from " + current + " to "
                    + target + ". Allowed: " + current.allowedTransitions());
        }
        checkRules(order, target);
        order.setStatus(target);
        if (target.isFinished()) {
            order.setClosedAt(OffsetDateTime.now());
        }
        record(order, current, target, comment);
        return order;
    }

    @Transactional
    public AssignmentResponse assign(Long orderId, AssignmentRequest request) {
        WorkOrder order = findOpen(orderId);
        Technician technician = technicians.findById(request.technicianId())
                .orElseThrow(() -> new NotFoundException("Technician", request.technicianId()));
        if (!technician.isActive()) {
            throw new BusinessRuleException(technician.getFullName() + " is not active");
        }
        var key = new OrderAssignment.Key(orderId, technician.getId());
        if (assignments.existsById(key)) {
            throw new ConflictException(technician.getFullName() + " is already in the team of this order");
        }
        OrderAssignment assignment = new OrderAssignment();
        assignment.setId(key);
        assignment.setOrder(order);
        assignment.setTechnician(technician);
        assignment.setRoleInOrder(request.roleInOrder().trim());
        return AssignmentResponse.from(assignments.save(assignment));
    }

    @Transactional
    public void unassign(Long orderId, Long technicianId) {
        findOpen(orderId);
        var key = new OrderAssignment.Key(orderId, technicianId);
        if (!assignments.existsById(key)) {
            throw new NotFoundException("Assignment of technician", technicianId);
        }
        assignments.deleteById(key);
    }

    // ---- helpers -----------------------------------------------------------------------------

    private void checkRules(WorkOrder order, WorkOrderStatus target) {
        if (target == WorkOrderStatus.READY_FOR_PICKUP
                && !diagnostics.existsByOrderIdAndOverallResult(order.getId(), DiagnosticResult.PASS)
                && !workLog.existsByOrderId(order.getId())) {
            throw new BusinessRuleException(
                    "Document the work first: add a work log entry or a PASS diagnostic report");
        }
        if (target == WorkOrderStatus.CLOSED && order.getFinalCost() == null) {
            throw new BusinessRuleException("Set the final cost before closing the order");
        }
    }

    private void record(WorkOrder order, WorkOrderStatus from, WorkOrderStatus to, String comment) {
        StatusHistoryEntry entry = new StatusHistoryEntry();
        entry.setOrder(order);
        entry.setFromStatus(from);
        entry.setToStatus(to);
        entry.setChangedBy(currentTechnician.optional().orElse(null));
        entry.setComment(comment == null || comment.isBlank() ? null : comment.trim());
        history.save(entry);
    }

    private String nextNumber() {
        String prefix = "WO-" + Year.now().getValue() + "-";
        int next = orders.findLastNumber(prefix)
                .map(last -> Integer.parseInt(last.substring(prefix.length())) + 1)
                .orElse(1);
        return prefix + String.format("%04d", next);
    }
}
