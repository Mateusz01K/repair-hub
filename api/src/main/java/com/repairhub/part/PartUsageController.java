package com.repairhub.part;

import com.repairhub.common.ConflictException;
import com.repairhub.common.NotFoundException;
import com.repairhub.part.PartDtos.PartUsageRequest;
import com.repairhub.part.PartDtos.PartUsageResponse;
import com.repairhub.workorder.WorkOrderService;
import jakarta.validation.Valid;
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

/** Parts used on an order. Using a part takes it from stock. */
@RestController
@RequestMapping("/api/orders/{orderId}/parts")
@Transactional(readOnly = true)
public class PartUsageController {

    private final PartRepository parts;
    private final PartUsageRepository usages;
    private final WorkOrderService orders;

    public PartUsageController(PartRepository parts, PartUsageRepository usages, WorkOrderService orders) {
        this.parts = parts;
        this.usages = usages;
        this.orders = orders;
    }

    @GetMapping
    public List<PartUsageResponse> list(@PathVariable Long orderId) {
        orders.find(orderId);
        return usages.findByOrderId(orderId).stream().map(PartUsageResponse::from).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public PartUsageResponse use(@PathVariable Long orderId, @Valid @RequestBody PartUsageRequest request) {
        var order = orders.findOpen(orderId);
        Part part = parts.findForUpdate(request.partId())
                .orElseThrow(() -> new NotFoundException("Part", request.partId()));
        if (part.getStockQuantity() < request.quantity()) {
            throw new ConflictException("Not enough " + part.getName() + " in stock: " + part.getStockQuantity()
                    + " left, " + request.quantity() + " requested");
        }
        part.setStockQuantity(part.getStockQuantity() - request.quantity());

        PartUsage usage = new PartUsage();
        usage.setOrder(order);
        usage.setPart(part);
        usage.setQuantity(request.quantity());
        return PartUsageResponse.from(usages.save(usage));
    }
}
