package com.attraction.session14_bai04.dto;

import com.attraction.session14_bai04.entity.ReservationStatus;
import java.time.LocalDateTime;

public record CheckoutResponse(
        Long reservationId,
        ReservationStatus status,
        LocalDateTime paidAt,
        String message
) {
}

