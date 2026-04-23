package com.attraction.session14_bai04.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

public record CreateReservationRequest(
        @NotBlank String customerRef,
        @NotEmpty List<@Valid ReserveItemRequest> items
) {
}

