package com.attraction.session14_bai04.dto;

public record ReservationDetailItemResponse(
        Long productId,
        String sku,
        String productName,
        Integer quantity
) {
}

