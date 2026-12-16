package com.digitalharbor.duckstore.api.dto;

import com.digitalharbor.duckstore.domain.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class StoreDtos {
    private StoreDtos() { }
    public record QuoteRequest(@NotNull Color color, @NotNull Size size,
                               @Positive int quantity, @NotBlank String country,
                               @NotNull ShippingMode shippingMode) { }
    public record PriceAdjustment(String description, BigDecimal amount) { }
    public record QuoteResponse(UUID warehouseDuckId, BigDecimal unitPrice,
                                PackageType packageType, List<Protection> protections,
                                BigDecimal merchandiseSubtotal, BigDecimal total,
                                List<PriceAdjustment> breakdown) { }
}
