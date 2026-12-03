package com.repairhub.device;

import com.repairhub.common.NotFoundException;
import com.repairhub.common.PageResponse;
import com.repairhub.customer.CustomerRepository;
import com.repairhub.device.DeviceDtos.DeviceRequest;
import com.repairhub.device.DeviceDtos.DeviceResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/devices")
@Transactional(readOnly = true)
public class DeviceController {

    private final DeviceRepository devices;
    private final CustomerRepository customers;

    public DeviceController(DeviceRepository devices, CustomerRepository customers) {
        this.devices = devices;
        this.customers = customers;
    }

    @GetMapping
    public PageResponse<DeviceResponse> list(@RequestParam(required = false) Long customerId,
                                             @PageableDefault(size = 50, sort = "id") Pageable pageable) {
        return PageResponse.of(devices.findByCustomer(customerId, pageable), DeviceResponse::from);
    }

    @GetMapping("/{id}")
    public DeviceResponse get(@PathVariable Long id) {
        return DeviceResponse.from(find(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public DeviceResponse create(@Valid @RequestBody DeviceRequest request) {
        Device device = new Device();
        apply(device, request);
        return DeviceResponse.from(devices.save(device));
    }

    @PutMapping("/{id}")
    @Transactional
    public DeviceResponse update(@PathVariable Long id, @Valid @RequestBody DeviceRequest request) {
        Device device = find(id);
        apply(device, request);
        return DeviceResponse.from(device);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Transactional
    public void delete(@PathVariable Long id) {
        devices.delete(find(id));
        devices.flush();
    }

    private Device find(Long id) {
        return devices.findById(id).orElseThrow(() -> new NotFoundException("Device", id));
    }

    private void apply(Device device, DeviceRequest request) {
        device.setCustomer(customers.findById(request.customerId())
                .orElseThrow(() -> new NotFoundException("Customer", request.customerId())));
        device.setType(request.type());
        device.setBrand(request.brand());
        device.setModel(request.model());
        device.setSerialNumber(request.serialNumber());
        device.setNotes(request.notes());
    }
}
