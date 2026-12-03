package com.repairhub.workorder;

import com.repairhub.common.PageResponse;
import com.repairhub.workorder.WorkOrderDtos.AssignmentRequest;
import com.repairhub.workorder.WorkOrderDtos.AssignmentResponse;
import com.repairhub.workorder.WorkOrderDtos.CreateOrderRequest;
import com.repairhub.workorder.WorkOrderDtos.HistoryResponse;
import com.repairhub.workorder.WorkOrderDtos.OrderDetail;
import com.repairhub.workorder.WorkOrderDtos.OrderListItem;
import com.repairhub.workorder.WorkOrderDtos.StatusChangeRequest;
import com.repairhub.workorder.WorkOrderDtos.UpdateOrderRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/orders")
public class WorkOrderController {

    private final WorkOrderService service;
    private final OrderAssignmentRepository assignments;

    public WorkOrderController(WorkOrderService service, OrderAssignmentRepository assignments) {
        this.service = service;
        this.assignments = assignments;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public PageResponse<OrderListItem> list(@RequestParam(required = false) WorkOrderStatus status,
                                            @RequestParam(required = false) WorkOrderKind kind,
                                            @RequestParam(required = false) Long technicianId,
                                            @RequestParam(required = false) String q,
                                            @PageableDefault(size = 20, sort = "createdAt",
                                                    direction = Sort.Direction.DESC) Pageable pageable) {
        return PageResponse.of(service.search(status, kind, technicianId, q, pageable), OrderListItem::from);
    }

    @GetMapping("/{id}")
    public OrderDetail get(@PathVariable Long id) {
        return service.detail(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDetail create(@Valid @RequestBody CreateOrderRequest request) {
        return service.detail(service.create(request).getId());
    }

    @PatchMapping("/{id}")
    public OrderDetail update(@PathVariable Long id, @Valid @RequestBody UpdateOrderRequest request) {
        service.update(id, request);
        return service.detail(id);
    }

    @PostMapping("/{id}/status")
    public OrderDetail changeStatus(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request) {
        service.changeStatus(id, request.to(), request.comment());
        return service.detail(id);
    }

    @GetMapping("/{id}/history")
    @Transactional(readOnly = true)
    public List<HistoryResponse> history(@PathVariable Long id) {
        return service.history(id).stream().map(HistoryResponse::from).toList();
    }

    @GetMapping("/{id}/assignments")
    @Transactional(readOnly = true)
    public List<AssignmentResponse> team(@PathVariable Long id) {
        service.find(id);
        return assignments.findByOrderId(id).stream().map(AssignmentResponse::from).toList();
    }

    @PostMapping("/{id}/assignments")
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentResponse assign(@PathVariable Long id, @Valid @RequestBody AssignmentRequest request) {
        return service.assign(id, request);
    }

    @DeleteMapping("/{id}/assignments/{technicianId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unassign(@PathVariable Long id, @PathVariable Long technicianId) {
        service.unassign(id, technicianId);
    }
}
