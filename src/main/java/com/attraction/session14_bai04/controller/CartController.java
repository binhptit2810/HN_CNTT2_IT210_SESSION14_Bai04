package com.attraction.session14_bai04.controller;

import com.attraction.session14_bai04.dto.CheckoutResponse;
import com.attraction.session14_bai04.dto.CreateReservationRequest;
import com.attraction.session14_bai04.dto.CreateReservationResponse;
import com.attraction.session14_bai04.dto.ReservationDetailResponse;
import com.attraction.session14_bai04.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reservations")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreateReservationResponse reserve(@Valid @RequestBody CreateReservationRequest request) {
        return cartService.createReservation(request);
    }

    @PostMapping("/{reservationId}/checkout")
    public CheckoutResponse checkout(@PathVariable Long reservationId) {
        return cartService.checkout(reservationId);
    }

    @PostMapping("/{reservationId}/cancel")
    public CheckoutResponse cancel(@PathVariable Long reservationId) {
        return cartService.cancel(reservationId);
    }

    @GetMapping("/{reservationId}")
    public ReservationDetailResponse getById(@PathVariable Long reservationId) {
        return cartService.getReservation(reservationId);
    }
}

