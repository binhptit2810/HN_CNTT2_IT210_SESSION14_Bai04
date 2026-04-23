package com.attraction.session14_bai04.dto;

import com.attraction.session14_bai04.entity.ReservationStatus;
import java.time.LocalDateTime;
import java.util.List;

public record ReservationDetailResponse(
        Long reservationId,
        String customerRef,
        ReservationStatus status,
        LocalDateTime createdAt,
        LocalDateTime expiresAt,
        LocalDateTime paidAt,
        List<ReservationDetailItemResponse> items
) {
}

