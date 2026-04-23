package com.attraction.session14_bai04.dto;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        Integer stockAvailable,
        Boolean active
) {
}

