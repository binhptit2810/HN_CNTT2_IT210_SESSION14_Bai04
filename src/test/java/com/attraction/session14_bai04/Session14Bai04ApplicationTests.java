package com.attraction.session14_bai04;

import static org.assertj.core.api.Assertions.assertThat;

import com.attraction.session14_bai04.dto.CheckoutResponse;
import com.attraction.session14_bai04.dto.CreateReservationRequest;
import com.attraction.session14_bai04.dto.CreateReservationResponse;
import com.attraction.session14_bai04.dto.ReserveItemRequest;
import com.attraction.session14_bai04.entity.CartReservation;
import com.attraction.session14_bai04.entity.Product;
import com.attraction.session14_bai04.entity.ReservationStatus;
import com.attraction.session14_bai04.repository.CartReservationRepository;
import com.attraction.session14_bai04.repository.ProductRepository;
import com.attraction.session14_bai04.service.CartService;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class Session14Bai04ApplicationTests {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CartReservationRepository cartReservationRepository;

    @Autowired
    private CartService cartService;

    @BeforeEach
    void setUp() {
        cartReservationRepository.deleteAll();
        productRepository.deleteAll();
    }

    @Test
    void reserveAndCheckoutShouldKeepDeductedStock() {
        Product product = createProduct("SKU-001", "Laptop", 10);

        CreateReservationRequest request = new CreateReservationRequest(
                "customer-a",
                List.of(new ReserveItemRequest(product.getId(), 3))
        );

        CreateReservationResponse reservation = cartService.createReservation(request);

        Product afterReserve = productRepository.findById(product.getId()).orElseThrow();
        assertThat(afterReserve.getStockAvailable()).isEqualTo(7);

        CheckoutResponse checkout = cartService.checkout(reservation.reservationId());
        assertThat(checkout.status()).isEqualTo(ReservationStatus.PAID);

        Product afterCheckout = productRepository.findById(product.getId()).orElseThrow();
        assertThat(afterCheckout.getStockAvailable()).isEqualTo(7);
    }

    @Test
    void expiredReservationShouldReleaseStock() {
        Product product = createProduct("SKU-002", "Headphone", 8);

        CreateReservationResponse reservationResponse = cartService.createReservation(new CreateReservationRequest(
                "customer-b",
                List.of(new ReserveItemRequest(product.getId(), 5))
        ));

        CartReservation reservation = cartReservationRepository.findById(reservationResponse.reservationId()).orElseThrow();
        reservation.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        cartReservationRepository.save(reservation);

        int released = cartService.releaseExpiredReservations();
        assertThat(released).isEqualTo(1);

        Product afterRelease = productRepository.findById(product.getId()).orElseThrow();
        assertThat(afterRelease.getStockAvailable()).isEqualTo(8);

        CartReservation updatedReservation = cartReservationRepository.findById(reservationResponse.reservationId()).orElseThrow();
        assertThat(updatedReservation.getStatus()).isEqualTo(ReservationStatus.EXPIRED);
    }

    private Product createProduct(String sku, String name, int stock) {
        Product product = new Product();
        product.setSku(sku);
        product.setName(name);
        product.setStockAvailable(stock);
        product.setActive(true);
        return productRepository.save(product);
    }
}
