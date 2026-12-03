package com.repairhub.part;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.OffsetDateTime;

public final class PartDtos {

    private PartDtos() {
    }

    public record PartRequest(
            @NotBlank @Size(max = 40) String sku,
            @NotBlank @Size(max = 160) String name,
            @NotBlank @Size(max = 60) String category,
            @Min(0) int stockQuantity,
            @Min(0) int minimumQuantity,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice) {
    }

    public record PartResponse(Long id, String sku, String name, String category, int stockQuantity,
                               int minimumQuantity, BigDecimal unitPrice, boolean lowStock) {

        public static PartResponse from(Part p) {
            return new PartResponse(p.getId(), p.getSku(), p.getName(), p.getCategory(), p.getStockQuantity(),
                    p.getMinimumQuantity(), p.getUnitPrice(), p.isLowStock());
        }
    }

    public record PartUsageRequest(@NotNull Long partId, @Min(1) int quantity) {
    }

    public record PartUsageResponse(Long id, Long partId, String sku, String name, int quantity,
                                    BigDecimal unitPrice, BigDecimal totalPrice, OffsetDateTime usedAt) {

        public static PartUsageResponse from(PartUsage u) {
            Part p = u.getPart();
            return new PartUsageResponse(u.getId(), p.getId(), p.getSku(), p.getName(), u.getQuantity(),
                    p.getUnitPrice(), p.getUnitPrice().multiply(BigDecimal.valueOf(u.getQuantity())), u.getUsedAt());
        }
    }
}
