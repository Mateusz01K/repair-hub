package com.repairhub.device;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class DeviceDtos {

    private DeviceDtos() {
    }

    public record DeviceRequest(
            @NotNull Long customerId,
            @NotNull DeviceType type,
            @Size(max = 80) String brand,
            @Size(max = 120) String model,
            @Size(max = 80) String serialNumber,
            String notes) {
    }

    public record DeviceResponse(Long id, Long customerId, String customerName, DeviceType type, String brand,
                                 String model, String serialNumber, String notes, String label) {

        public static DeviceResponse from(Device d) {
            return new DeviceResponse(d.getId(), d.getCustomer().getId(), d.getCustomer().getFullName(), d.getType(),
                    d.getBrand(), d.getModel(), d.getSerialNumber(), d.getNotes(), d.label());
        }
    }
}
