package com.digitalharbor.duckstore.api.dto;

import com.digitalharbor.duckstore.domain.Color;
import com.digitalharbor.duckstore.domain.Size;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.util.UUID;

public final class WarehouseDtos {
    private WarehouseDtos() { }
    public record DuckResponse(UUID id, Color color, Size size, BigDecimal price, int quantity) { }
    public record AddDuckRequest(@NotNull Color color, @NotNull Size size,
                                 @NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
                                 @Positive int quantity) { }
    public record EditDuckRequest(@NotNull @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal price,
                                  @Positive int quantity) { }
    public record PageResponse<T>(java.util.List<T> content, int page, int size,
                                  long totalElements, int totalPages, boolean first, boolean last) { }
}
