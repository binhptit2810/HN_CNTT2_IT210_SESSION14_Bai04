package com.attraction.session14_bai04.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public record ReserveItemRequest(
        @NotNull Long productId,
        @NotNull @Min(1) Integer quantity
) {
}

